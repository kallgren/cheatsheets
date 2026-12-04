(ns app.core
  (:require [uix.core :refer [defui $]]
            [uix.dom]))

(defui app []
  ($ :main {:class "page p-6"}
     ($ :div {:class "tile max-w-xs"}
        ($ :h1 {:class "tile-label"} "Cheatsheets"))))

(defonce root
  (uix.dom/create-root (js/document.getElementById "app")))

(defn ^:export init []
  (uix.dom/render-root ($ app) root))
