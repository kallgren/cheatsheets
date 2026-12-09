(ns app.hotkeys
  "Single-key bindings from app.keymap. Keys are ignored while typing in a field,
   while a modifier is held, and while a dialog marked `data-capture-keys` is open."
  (:require [app.keymap :as keymap]
            [app.route :as route]
            [uix.core :as uix :refer [defhook]]))

(defn- typing? [el]
  (or (.-isContentEditable el)
      (contains? #{"INPUT" "TEXTAREA" "SELECT"} (.-tagName el))))

(defn- capturing-keys? []
  (boolean (js/document.querySelector "[data-capture-keys]")))

(defn plain-key? [e]
  (not (or (.-defaultPrevented e) (.-metaKey e) (.-ctrlKey e) (.-altKey e)
           (typing? (.-target e))
           (capturing-keys?))))

(defhook use-hotkey
  "Calls `(on-press e)` whenever the binding `id` is pressed as a plain key."
  [id on-press]
  (let [press (uix/use-effect-event on-press)
        key   (keymap/key-of id)]
    (uix/use-effect
     (fn []
       (let [on-key (fn [e]
                      (when (and (= key (.-key e)) (plain-key? e))
                        (press e)))]
         (js/window.addEventListener "keydown" on-key)
         #(js/window.removeEventListener "keydown" on-key)))
     [key])))

(defn- go! [route]
  (set! js/location.hash (route/route->hash route)))

(defhook use-hotkeys
  "The app-wide moves: go home, go up a level."
  []
  (use-hotkey :go-home #(go! []))
  (use-hotkey :go-up #(go! (route/up (route/hash->route js/location.hash)))))
