(ns app.revalidate
  (:require [app.fetch :as fetch]
            [app.source-sync :as sync]
            [uix.core :as uix]))

(defn use-revalidate [{:keys [config on-cache]}]
  (let [config-ref   (uix/use-ref config)
        on-cache-ref (uix/use-ref on-cache)
        url          (:gist-url config)]
    (reset! config-ref config)
    (reset! on-cache-ref on-cache)
    (uix/use-effect
     (fn []
       (when url
         (let [run (fn []
                     (.then (fetch/fetch-text url)
                            (fn [outcome]
                              (let [{:keys [cache log]}
                                    (sync/revalidate {:config @config-ref :url url :outcome outcome})]
                                (when cache (@on-cache-ref cache))
                                (when log (js/console.warn "cheatsheets: revalidate failed:" log))))))
               on-visible (fn []
                            (when (= "visible" js/document.visibilityState) (run)))]
           (run)
           (js/document.addEventListener "visibilitychange" on-visible)
           #(js/document.removeEventListener "visibilitychange" on-visible))))
     [url])))
