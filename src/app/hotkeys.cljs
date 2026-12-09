(ns app.hotkeys
  "Single-key navigation: h goes home, u goes up a level."
  (:require [app.route :as route]
            [uix.core :as uix]))

(defn- typing? [el]
  (or (.-isContentEditable el)
      (contains? #{"INPUT" "TEXTAREA" "SELECT"} (.-tagName el))))

(defn- plain-key? [e]
  (not (or (.-defaultPrevented e) (.-metaKey e) (.-ctrlKey e) (.-altKey e)
           (typing? (.-target e)))))

(defn- go! [route]
  (set! js/location.hash (route/route->hash route)))

(defn use-hotkeys []
  (uix/use-effect
   (fn []
     (let [on-key (fn [e]
                    (when (plain-key? e)
                      (case (.-key e)
                        "h" (go! [])
                        "u" (go! (route/up (route/hash->route js/location.hash)))
                        nil)))]
       (js/window.addEventListener "keydown" on-key)
       #(js/window.removeEventListener "keydown" on-key)))
   []))
