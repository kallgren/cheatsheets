(ns app.cursor
  "The keyboard Cursor over a screen's tile grid, after OnTop's: a marked tile
   held as state (not DOM focus), dormant until a navigation key wakes it. `move`
   and `landing` are the pure decisions; `use-grid-cursor` wraps them in state and
   the hotkeys. Once awake the mark follows you across screens, so opening a tile
   with `o` and going back with `u` keeps it alive. Esc or reaching for the mouse
   puts it back to sleep. Inert on touch, since the keys never fire."
  (:require [app.hotkeys :refer [use-hotkey]]
            [app.route :as route]
            [clojure.string :as str]
            [uix.core :as uix :refer [defhook]]))

;; ── Decisions ────────────────────────────────────────────────────────────────

(defn move
  "The marked index after moving `dir` (:left :right :up :down) in a grid of `n`
   tiles laid out `cols` wide. A dormant cursor (nil) wakes onto the first tile.
   Moves stop at the grid's edges rather than wrapping. Moving down from above a
   short last row lands on that row's last tile. nil when there are no tiles."
  [cursor dir n cols]
  (when (pos? n)
    (if (nil? cursor)
      0
      (let [c   (min cursor (dec n))
            col (mod c cols)
            row (quot c cols)]
        (case dir
          :left  (if (pos? col) (dec c) c)
          :right (if (and (< col (dec cols)) (< (inc c) n)) (inc c) c)
          :up    (if (pos? row) (- c cols) c)
          :down  (cond
                   (< (+ c cols) n)               (+ c cols)
                   (< row (quot (dec n) cols))    (dec n)
                   :else                          c))))))

(defn landing
  "Where an awake cursor lands after the route goes `from` → `to`, given the new
   screen's `tiles`. Going up lands on the tile you came from; anything else lands
   on the first tile."
  [from to tiles]
  (let [k (count to)]
    (or (when (and (< k (count from)) (= to (subvec from 0 k)))
          (let [came-from (subvec from 0 (inc k))]
            (first (keep-indexed (fn [i {:keys [href]}]
                                   (when (= came-from (route/hash->route href)) i))
                                 tiles))))
        0)))

;; ── Hook ─────────────────────────────────────────────────────────────────────

(defn- grid-columns []
  (if-let [grid (js/document.querySelector ".tile-grid")]
    (max 1 (count (str/split (str/trim (.-gridTemplateColumns (js/getComputedStyle grid)))
                             #"\s+")))
    1))

(defhook use-grid-cursor
  "Owns the Cursor over `tiles` on the screen at `route`. Returns the marked
   tile's index, or nil while dormant."
  [{:keys [tiles route]}]
  (let [n                  (count tiles)
        [mark set-mark!]   (uix/use-state nil)
        prev-route         (uix/use-ref route)
        step!              (fn [dir]
                             (when (pos? n)
                               (set-mark! #(move % dir n (grid-columns)))))]
    (use-hotkey :move-left #(step! :left))
    (use-hotkey :move-down #(step! :down))
    (use-hotkey :move-up #(step! :up))
    (use-hotkey :move-right #(step! :right))
    (use-hotkey :open #(when-let [{:keys [href]} (and mark (get tiles (min mark (dec n))))]
                         (set! js/location.hash href)))
    (use-hotkey :dismiss #(set-mark! nil))
    (uix/use-effect
     ;; A new screen: an awake mark carries over to where `landing` puts it.
     (fn []
       (let [from @prev-route]
         (reset! prev-route route)
         (when (not= from route)
           (set-mark! #(when % (landing from route tiles))))))
     [route tiles])
    (uix/use-effect
     ;; Reaching for the mouse puts the mark to sleep, like a click drops focus.
     (fn []
       (when mark
         (let [dismiss #(set-mark! nil)]
           (js/window.addEventListener "pointerdown" dismiss)
           #(js/window.removeEventListener "pointerdown" dismiss))))
     [mark])
    (uix/use-effect
     (fn []
       (some-> (js/document.querySelector "[data-cursor]")
               (.scrollIntoView #js {:block "nearest"})))
     [mark route])
    (when (and mark (pos? n))
      (min mark (dec n)))))
