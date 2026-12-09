(ns app.help
  "The keyboard-shortcuts overlay, ported from OnTop. It owns whether it's open,
   opens on `?` or a click of the wide-only corner glyph, and renders app.keymap
   so the list can't drift from the live bindings. While open it carries
   `data-capture-keys`, which sends every other hotkey dormant; Esc, `?` or a
   click on the backdrop closes it."
  (:require [app.hotkeys :refer [use-hotkey]]
            [app.keymap :as keymap]
            [uix.core :as uix :refer [defui $]]))

(defui key-cap [{:keys [label]}]
  ($ :kbd {:class "key-cap"} label))

(defui shortcut-group [{:keys [label bindings]}]
  ($ :section
     ($ :h3 {:class "help-group"} label)
     (for [{:keys [id desc key cap]} bindings]
       ($ :div {:key id :class "help-row"}
          ($ :span desc)
          ($ key-cap {:label (or cap key)})))))

(defui overlay [{:keys [on-close]}]
  (uix/use-effect
   (fn []
     (let [on-key (fn [e]
                    (when (contains? #{"Escape" (keymap/key-of :help)} (.-key e))
                      (.preventDefault e)
                      (on-close)))]
       (js/window.addEventListener "keydown" on-key)
       #(js/window.removeEventListener "keydown" on-key)))
   [on-close])
  ($ :div {:class "help-backdrop" :data-capture-keys true :on-click on-close}
     ($ :div {:class      "help"
              :role       "dialog"
              :aria-modal true
              :aria-label "Keyboard shortcuts"
              :on-click   #(.stopPropagation %)}
        ($ :button {:class "help-close" :aria-label "Close" :on-click on-close} "✕")
        ($ :h2 {:class "help-title"} "Keyboard shortcuts")
        (let [by-group (group-by :group keymap/bindings)]
          (for [{:keys [id label]} keymap/groups]
            ($ shortcut-group {:key id :label label :bindings (by-group id)}))))))

(defui view []
  (let [[open? set-open!] (uix/use-state false)
        close!            (uix/use-callback #(set-open! false) [])]
    (use-hotkey :help #(set-open! true))
    ($ :<>
       ($ :button {:class    "help-button"
                   :aria-label "Keyboard shortcuts"
                   :title    "Keyboard shortcuts"
                   :on-click #(set-open! true)}
          "?")
       (when open?
         ($ overlay {:on-close close!})))))
