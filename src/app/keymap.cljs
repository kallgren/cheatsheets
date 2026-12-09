(ns app.keymap
  "The one catalog of keyboard bindings, ported from OnTop. Pure data: a binding's
   `:id` is what the code that wires it looks up, while `:key`, `:cap`, `:desc` and
   `:group` drive the help overlay, so a binding and its help line can never
   disagree. `:cap` is the face shown on the key cap when it differs from the raw
   event key. `groups` fixes the overlay's section order and labels.")

(def groups
  [{:id :navigation :label "Navigation"}
   {:id :actions    :label "Actions"}
   {:id :general    :label "General"}])

(def bindings
  [{:id :move-left  :key "h" :group :navigation :desc "Move left"}
   {:id :move-down  :key "j" :group :navigation :desc "Move down"}
   {:id :move-up    :key "k" :group :navigation :desc "Move up"}
   {:id :move-right :key "l" :group :navigation :desc "Move right"}
   {:id :open       :key "o" :group :actions :desc "Open the marked category or cheat sheet"}
   {:id :go-up      :key "u" :group :actions :desc "Go up a level"}
   {:id :go-home    :key "g" :group :actions :desc "Go home"}
   {:id :find       :key "k" :cap "⌘K" :modifier? true :group :actions :desc "Find a cheat sheet"}
   {:id :dismiss    :key "Escape" :cap "Esc" :group :general :desc "Clear the mark"}
   {:id :help       :key "?" :group :general :desc "Show this shortcuts list"}])

(def ^:private by-id
  (into {} (map (juxt :id identity)) bindings))

(defn key-of [id]
  (:key (by-id id)))
