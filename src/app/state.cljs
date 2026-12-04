(ns app.state
  (:require [app.storage :as storage]
            [uix.core :as uix]))

(defonce state
  (atom {:config   (storage/read-config)
         :cache    (storage/read-cache)
         :pasting? false}))

(defn- subscribe [on-change]
  (let [k (random-uuid)]
    (add-watch state k (fn [_ _ _ _] (on-change)))
    #(remove-watch state k)))

(defn use-subscribe [k]
  (uix/use-sync-external-store subscribe (uix/use-callback #(get @state k) [k])))

(defn cache! [text]
  (storage/write-cache! text)
  (swap! state assoc :cache text))

(defn connect! [{:keys [config cache]}]
  (storage/write-config! config)
  (when cache (cache! cache))
  (swap! state assoc :config config :pasting? false))

(defn open-prompt! []
  (swap! state assoc :pasting? true))

(defn close-prompt! []
  (swap! state assoc :pasting? false))
