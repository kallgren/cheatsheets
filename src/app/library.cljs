(ns app.library
  (:require [app.unicode :as unicode]
            [clojure.string :as str]))

(defn- heading [line]
  (when-let [[_ hashes text] (re-matches #"^(#{1,2})[ \t]+(.*?)[ \t]*$" line)]
    [(count hashes) text]))

(defn- last-index [v]
  (dec (count v)))

(defn- add-line [categories line]
  (let [[level title] (heading line)
        sheets-path  [(last-index categories) :sheets]]
    (cond
      (= 1 level) (conj categories {:name title :sheets []})
      (empty? categories) categories
      (= 2 level) (update-in categories sheets-path conj {:name title :lines []})
      (empty? (get-in categories sheets-path)) categories
      :else (update-in categories (conj sheets-path (last-index (get-in categories sheets-path)) :lines)
                       conj line))))

(defn- finish-sheet [{:keys [name lines]}]
  {:name name :body (str/trim (str/join "\n" lines))})

(defn categories [text]
  (->> (str/split-lines text)
       (reduce add-line [])
       (filter (comp seq :sheets))
       (mapv #(update % :sheets (partial mapv finish-sheet)))))

(def ^:private emoji
  (js/RegExp.
   (str "[#*0-9]\\uFE0F?\\u20E3"
        "|\\p{Regional_Indicator}+"
        "|\\p{Extended_Pictographic}[\\uFE0E\\uFE0F\\p{Emoji_Modifier}\\u{E0020}-\\u{E007F}]*"
        "(?:\\u200D\\p{Extended_Pictographic}[\\uFE0E\\uFE0F\\p{Emoji_Modifier}]*)*")
   "gu"))

(defn- slug [title position]
  (let [s (-> (unicode/nfc (str/trim title))
              (str/replace emoji "-")
              (str/replace (js/RegExp. "[\\uFE0E\\uFE0F\\u200C\\u200D]" "gu") "")
              str/lower-case
              (str/replace (js/RegExp. "[^\\p{L}\\p{M}\\p{N}]+" "gu") "-")
              (str/replace #"^-+|-+$" ""))]
    (if (str/blank? s) (str position) s)))

(defn- href [& slugs]
  (str "#/" (str/join "/" slugs)))

(defn- with-slugs [items]
  (vec (map-indexed (fn [i item] (assoc item :slug (slug (:name item) (inc i)))) items)))

(defn- by-slug [items s]
  (some #(when (= s (:slug %)) %) items))

(defn- tiles [items & parent-slugs]
  (mapv (fn [{:keys [name slug]}] {:name name :href (apply href (concat parent-slugs [slug]))})
        items))

(def ^:private home-crumb {:name "Home" :href "#/"})

(defn- home-screen [categories]
  {:screen     :home
   :breadcrumb []
   :tiles      (tiles categories)})

(defn- category-screen [{:keys [name slug sheets]}]
  {:screen     :category
   :title      name
   :breadcrumb [home-crumb {:name name :href (href slug)}]
   :tiles      (tiles (with-slugs sheets) slug)})

(defn- sheet-screen [category {:keys [name body]}]
  {:screen     :sheet
   :title      name
   :body       body
   :breadcrumb [home-crumb {:name (:name category) :href (href (:slug category))}]})

(defn screen [text route]
  (let [all-categories (with-slugs (categories text))
        [c s & more]   route
        category       (by-slug all-categories c)
        sheet          (when (and category s) (by-slug (with-slugs (:sheets category)) s))]
    (cond
      (and category (nil? s)) (category-screen category)
      (and sheet (empty? more)) (sheet-screen category sheet)
      :else (home-screen all-categories))))

(defn sheets
  "Every Cheat Sheet in document order, with its Category's name and its href."
  [text]
  (vec (for [category (with-slugs (categories text))
             sheet    (with-slugs (:sheets category))]
         {:name     (:name sheet)
          :category (:name category)
          :href     (href (:slug category) (:slug sheet))})))
