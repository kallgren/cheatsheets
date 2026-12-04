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

(defn screen [text _route]
  {:screen :home
   :tiles  (mapv #(select-keys % [:name]) (categories text))})
