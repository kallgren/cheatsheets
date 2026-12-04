(ns app.library
  (:require [clojure.string :as str]))

(defn- heading [line]
  (when-let [[_ hashes text] (re-matches #"^(#{1,2})[ \t]+(.*?)[ \t]*$" line)]
    [(count hashes) text]))

(defn- last-index [v]
  (dec (count v)))

(defn- add-line [cats line]
  (let [[level title] (heading line)
        sheets-path  [(last-index cats) :sheets]]
    (cond
      (= 1 level) (conj cats {:name title :sheets []})
      (empty? cats) cats
      (= 2 level) (update-in cats sheets-path conj {:name title :lines []})
      (empty? (get-in cats sheets-path)) cats
      :else (update-in cats (conj sheets-path (last-index (get-in cats sheets-path)) :lines)
                       conj line))))

(defn- finish-sheet [{:keys [name lines]}]
  {:name name :body (str/trim (str/join "\n" lines))})

(defn categories [text]
  (->> (str/split-lines text)
       (reduce add-line [])
       (filter (comp seq :sheets))
       (mapv #(update % :sheets (partial mapv finish-sheet)))))

(defn- slug [title position]
  (let [s (-> (.normalize (str/trim title) "NFC")
              str/lower-case
              (str/replace (js/RegExp. "[^\\p{L}\\p{N}]+" "gu") "-")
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

(defn- home-screen [cats]
  {:screen     :home
   :breadcrumb []
   :tiles      (tiles cats)})

(defn- category-screen [{:keys [name slug sheets]}]
  {:screen     :category
   :title      name
   :breadcrumb [home-crumb {:name name}]
   :tiles      (tiles (with-slugs sheets) slug)})

(defn- sheet-screen [category {:keys [name body]}]
  {:screen     :sheet
   :title      name
   :body       body
   :breadcrumb [home-crumb {:name (:name category) :href (href (:slug category))} {:name name}]})

(defn screen [text route]
  (let [cats       (with-slugs (categories text))
        [c s & more] route
        category   (by-slug cats c)
        sheet      (when (and category s) (by-slug (with-slugs (:sheets category)) s))]
    (cond
      (and category (nil? s)) (category-screen category)
      (and sheet (empty? more)) (sheet-screen category sheet)
      :else (home-screen cats))))

(defn- decode [segment]
  (.normalize (try (js/decodeURIComponent segment)
                   (catch :default _ segment))
              "NFC"))

(defn hash->route [hash]
  (->> (str/split (str/replace hash #"^#?/?" "") #"/")
       (remove str/blank?)
       (mapv decode)))
