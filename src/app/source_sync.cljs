(ns app.source-sync
  (:require [app.config :as config]
            [app.library :as library]))

(defn initial-state [{:keys [config cache demo]}]
  (cond
    (and (:gist-url config) cache) {:prompt? false :source :gist :shows :gist :text cache}
    (:gist-url config)             {:prompt? false :source :gist :shows :demo :text demo}
    (:demo? config)                {:prompt? false :source :demo :shows :demo :text demo}
    :else                          {:prompt? true :source :none :shows :demo :text demo}))

(defn choose-demo [config]
  (-> config (dissoc :gist-url) (assoc :demo? true)))

(defn resolve-paste [input]
  (if-let [url (config/raw-url input)]
    {:url url}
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

(defn revalidate [{:keys [config url outcome]}]
  (if (= url (:gist-url config))
    (if-let [error (outcome-error outcome)]
      {:log error}
      {:cache (:text outcome)})
    {}))
