(ns app.core
  (:require [app.library :as library]
            [app.router :as router]
            [app.sheet :as sheet]
            [shadow.resource :as rc]
            [uix.core :refer [defui $]]
            [uix.dom]))

(def demo-sheets (rc/inline "app/demo-content.md"))

(defui tile [{:keys [name href]}]
  ($ :a {:class "tile" :href href}
     ($ :span {:class "tile-label"} name)))

(defui breadcrumb-nav [{:keys [crumbs]}]
  ($ :nav {:class "breadcrumb" :aria-label "Breadcrumb"}
     (map-indexed (fn [i {:keys [name href]}]
                    ($ :span {:key i :class "breadcrumb-item"}
                       (if href
                         ($ :a {:href href} name)
                         ($ :span {:aria-current "page"} name))))
                  crumbs)))

(defui grid-screen [{:keys [title breadcrumb tiles]}]
  ($ :main {:class "page p-4 sm:p-6"}
     (when (seq breadcrumb) ($ breadcrumb-nav {:crumbs breadcrumb}))
     ($ :h1 {:class "sr-only"} (or title "Cheatsheets"))
     ($ :div {:class "tile-grid"}
        (map-indexed (fn [i t] ($ tile (assoc t :key i))) tiles))))

(defui app [{:keys [text]}]
  (let [{:keys [screen breadcrumb] :as s} (library/screen text (router/use-route))]
    (case screen
      :sheet ($ sheet/sheet-screen s ($ breadcrumb-nav {:crumbs breadcrumb}))
      ($ grid-screen s))))

(defonce root
  (uix.dom/create-root (js/document.getElementById "app")))

(defn ^:export init []
  (uix.dom/render-root ($ app {:text demo-sheets}) root))
