(ns app.core
  (:require [app.library :as library]
            [shadow.resource :as rc]
            [uix.core :refer [defui $]]
            [uix.dom]))

(def demo-sheets (rc/inline "app/demo-content.md"))

(defui tile [{:keys [name]}]
  ($ :div {:class "tile"}
     ($ :span {:class "tile-label"} name)))

(defui home [{:keys [tiles]}]
  ($ :main {:class "page p-4 sm:p-6"}
     ($ :h1 {:class "sr-only"} "Cheatsheets")
     ($ :div {:class "tile-grid"}
        (map-indexed (fn [i t] ($ tile (assoc t :key i))) tiles))))

(defui app [{:keys [text]}]
  ($ home (library/screen text [])))

(defonce root
  (uix.dom/create-root (js/document.getElementById "app")))

(defn ^:export init []
  (uix.dom/render-root ($ app {:text demo-sheets}) root))
