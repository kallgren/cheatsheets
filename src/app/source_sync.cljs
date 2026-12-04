(ns app.source-sync
  (:require [app.config :as config]
            [app.library :as library]))

(defn start [{:keys [config cache demo]}]
  (cond
    (:gist-url config) {:view :home :source :gist :text (or cache demo)}
    (:demo? config)    {:view :home :source :demo :text demo}
    :else              {:view :paste}))

(defn choose-demo [config]
  (-> config (dissoc :gist-url) (assoc :demo? true)))

(defn paste-target [input]
  (if-let [url (config/raw-url input)]
    {:fetch url}
    {:error "That isn't a gist URL. Paste the gist page link or a raw file link."}))

(defn- outcome-error [{:keys [ok? error status text]}]
  (cond
    (and (not ok?) (= error :http))
    (str "Couldn't load " config/source-file " from that gist (HTTP " status ").")

    (not ok?)
    "Couldn't reach GitHub. Check the URL and your connection."

    (empty? (library/categories text))
    (str config/source-file " has no Category yet: add a # heading with at least one ## sheet under it.")))

(defn paste-result [{:keys [config url outcome]}]
  (if-let [error (outcome-error outcome)]
    {:error error}
    {:config (-> config (dissoc :demo?) (assoc :gist-url url))
     :cache  (:text outcome)}))

(defn revalidate-url [config]
  (:gist-url config))

(defn revalidate [{:keys [config url outcome]}]
  (cond
    (not= url (revalidate-url config)) {}
    (outcome-error outcome)            {:log (outcome-error outcome)}
    :else                              {:show (:text outcome) :cache (:text outcome)}))
