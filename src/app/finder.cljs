(ns app.finder
  "Cmd-K / Ctrl-K dialog for jumping to a Cheat Sheet by name."
  (:require [app.fuzzy :as fuzzy]
            [app.keymap :as keymap]
            [uix.core :as uix :refer [defui $]]))

(defn- shortcut? [e]
  (and (or (.-metaKey e) (.-ctrlKey e))
       (= (keymap/key-of :find) (.toLowerCase (.-key e)))))

(defui highlighted [{:keys [text indices]}]
  (let [hits (set indices)]
    (map-indexed (fn [i c]
                   (if (hits i)
                     ($ :mark {:key i :class "finder-hit"} c)
                     c))
                 (fuzzy/code-points text))))

(defui finder-dialog [{:keys [sheets on-close]}]
  (let [[query set-query!]       (uix/use-state "")
        [selected set-selected!] (uix/use-state 0)
        results                  (uix/use-memo #(fuzzy/search query sheets) [query sheets])
        list-ref                 (uix/use-ref nil)
        go!                      (fn [{:keys [href]}]
                                   (on-close)
                                   (set! js/location.hash href))
        on-key                   (fn [e]
                                   (case (.-key e)
                                     "ArrowDown" (do (.preventDefault e)
                                                     (set-selected! #(min (inc %) (dec (count results)))))
                                     "ArrowUp"   (do (.preventDefault e)
                                                     (set-selected! #(max (dec %) 0)))
                                     "Enter"     (when-let [r (get results selected)]
                                                   (.preventDefault e)
                                                   (go! r))
                                     "Escape"    (do (.preventDefault e) (on-close))
                                     nil))]
    (uix/use-effect
     (fn []
       (when-let [el (some-> @list-ref (.querySelector "[aria-selected=true]"))]
         (.scrollIntoView el #js {:block "nearest"})))
     [selected])
    ($ :div {:class "finder-backdrop" :on-mouse-down on-close}
       ($ :div {:class         "finder"
                :role          "dialog"
                :aria-modal    true
                :aria-label    "Find a cheat sheet"
                :on-mouse-down #(.stopPropagation %)}
          ($ :input {:class                 "finder-input"
                     :type                  "text"
                     :placeholder           "Find a cheat sheet…"
                     :auto-focus            true
                     :auto-complete         "off"
                     :spell-check           false
                     :role                  "combobox"
                     :aria-expanded         true
                     :aria-controls         "finder-results"
                     :aria-activedescendant (when (seq results) (str "finder-result-" selected))
                     :value                 query
                     :on-change             (fn [e]
                                              (set-query! (.. e -target -value))
                                              (set-selected! 0))
                     :on-key-down           on-key})
          (if (seq results)
            ($ :ul {:id "finder-results" :class "finder-results" :role "listbox" :ref list-ref}
               (map-indexed
                (fn [i {:keys [name category href indices] :as r}]
                  ($ :li {:key           href
                          :id            (str "finder-result-" i)
                          :role          "option"
                          :aria-selected (= i selected)
                          :class         "finder-result"
                          :on-mouse-move #(when (not= i selected) (set-selected! i))
                          :on-click      #(go! r)}
                     ($ :span {:class "finder-name"} ($ highlighted {:text name :indices indices}))
                     ($ :span {:class "finder-category"} category)))
                results))
            ($ :p {:class "finder-empty"} "No cheat sheets match."))))))

(defui finder
  "Listens for Cmd-K / Ctrl-K anywhere on the page and opens the dialog."
  [{:keys [sheets]}]
  (let [[open? set-open!] (uix/use-state false)]
    (uix/use-effect
     (fn []
       (let [on-key (fn [e]
                      (when (shortcut? e)
                        (.preventDefault e)
                        (set-open! not)))]
         (js/window.addEventListener "keydown" on-key)
         #(js/window.removeEventListener "keydown" on-key)))
     [])
    (when open?
      ($ finder-dialog {:sheets sheets :on-close #(set-open! false)}))))
