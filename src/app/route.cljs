(ns app.route
  (:require [app.unicode :as unicode]
            [clojure.string :as str]))

(defn- decode [segment]
  (unicode/nfc (try (js/decodeURIComponent segment)
                    (catch :default _ segment))))

(defn hash->route [hash]
  (->> (str/split (str/replace hash #"^#?/?" "") #"/")
       (remove str/blank?)
       (mapv decode)))

(defn route->hash [route]
  (str "#/" (str/join "/" (map js/encodeURIComponent route))))

(defn up
  "The route one level above: a Cheat Sheet's Category, or home from a Category."
  [route]
  (vec (butlast route)))
