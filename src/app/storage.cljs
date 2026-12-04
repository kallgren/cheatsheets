(ns app.storage
  (:require [app.config :as config]))

(def config-key "cheatsheets/config")
(def cache-key "cheatsheets/source-text")

(defn- get-item [k]
  (try (.getItem js/localStorage k) (catch :default _ nil)))

(defn- set-item! [k v]
  (try (.setItem js/localStorage k v) (catch :default _ nil)))

(defn read-config []
  (config/parse (get-item config-key)))

(defn write-config! [c]
  (set-item! config-key (config/serialize c)))

(defn read-cache []
  (get-item cache-key))

(defn write-cache! [text]
  (set-item! cache-key text))
