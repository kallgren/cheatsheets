(ns app.router
  (:require [app.library :as library]
            [uix.core :as uix]))

(defn- current-route []
  (library/hash->route js/location.hash))

(defn use-route []
  (let [[route set-route!] (uix/use-state current-route)]
    (uix/use-effect
     (fn []
       (let [on-change (fn [] (set-route! (current-route)) (js/window.scrollTo 0 0))]
         (js/window.addEventListener "hashchange" on-change)
         #(js/window.removeEventListener "hashchange" on-change)))
     [])
    route))
