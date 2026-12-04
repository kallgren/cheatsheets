(ns app.revalidate
  (:require [app.fetch :as fetch]
            [app.source-sync :as sync]
            [app.storage :as storage]
            [uix.core :as uix]))

(defn use-revalidate [{:keys [config on-show]}]
  (let [config-ref (uix/use-ref config)
        on-show-ref (uix/use-ref on-show)
        url (sync/revalidate-url config)]
    (reset! config-ref config)
    (reset! on-show-ref on-show)
    (uix/use-effect
     (fn []
       (when url
         (let [run (fn []
                     (.then (fetch/fetch-text url)
                            (fn [outcome]
                              (let [{:keys [show cache log]}
                                    (sync/revalidate {:config @config-ref :url url :outcome outcome})]
                                (when cache (storage/write-cache! cache))
                                (when show (@on-show-ref show))
                                (when log (js/console.warn "cheatsheets: revalidate failed:" log))))))
               on-visible (fn []
                            (when (= "visible" js/document.visibilityState) (run)))]
           (run)
           (js/document.addEventListener "visibilitychange" on-visible)
           #(js/document.removeEventListener "visibilitychange" on-visible))))
     [url])))
