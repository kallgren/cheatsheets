(ns app.config
  (:require [clojure.string :as str]))

(def source-file "cheatsheets.md")

(def ^:private fields
  [[:gist-url "gistUrl" string?]
   [:demo? "demo" boolean?]])

(defn- parse-json-object [s]
  (try
    (let [m (js->clj (js/JSON.parse s))]
      (when (map? m) m))
    (catch :default _ nil)))

(defn parse [s]
  (let [m (parse-json-object s)]
    (reduce (fn [acc [k json-key valid?]]
              (let [v (get m json-key)]
                (cond-> acc (valid? v) (assoc k v))))
            {}
            fields)))

(defn serialize [config]
  (js/JSON.stringify
   (clj->js (reduce (fn [acc [k json-key valid?]]
                      (let [v (get config k)]
                        (cond-> acc (valid? v) (assoc json-key v))))
                    {}
                    fields))))

(def ^:private gist-pattern
  #"^(?:https?://)?gist\.github(?:usercontent)?\.com/([^/?#\s]+)/([^/?#\s]+)")

(defn raw-url [s]
  (when-let [[_ user id] (re-find gist-pattern (str/trim (str s)))]
    (str "https://gist.githubusercontent.com/" user "/" id "/raw/" source-file)))
