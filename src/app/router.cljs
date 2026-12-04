(ns app.router
  (:require [app.route :as route]
            [uix.core :as uix]))

(defn- current-route []
  (route/hash->route js/location.hash))

(defn use-route []
  (let [[route set-route!] (uix/use-state current-route)]
    (uix/use-effect
     (fn []
       (let [on-change (fn [] (set-route! (current-route)) (js/window.scrollTo 0 0))]
         (js/window.addEventListener "hashchange" on-change)
         #(js/window.removeEventListener "hashchange" on-change)))
     [])
    route))
