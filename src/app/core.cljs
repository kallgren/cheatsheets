(ns app.core
  (:require [app.library :as library]
            [app.revalidate :as revalidate]
            [app.router :as router]
            [app.sheet :as sheet]
            [app.source-sync :as sync]
            [app.source-view :as source-view]
            [app.storage :as storage]
            [shadow.resource :as rc]
            [uix.core :as uix :refer [defui $]]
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

(defui grid-screen [{:keys [title breadcrumb tiles footer]}]
  ($ :main {:class "page p-4 sm:p-6"}
     (when (seq breadcrumb) ($ breadcrumb-nav {:crumbs breadcrumb}))
     ($ :h1 {:class "sr-only"} (or title "Cheatsheets"))
     ($ :div {:class "tile-grid"}
        (map-indexed (fn [i t] ($ tile (assoc t :key i))) tiles))
     footer))

(defui app [{:keys [demo]}]
  (let [route (router/use-route)
        [config set-config!] (uix/use-state storage/read-config)
        [cache set-cache!] (uix/use-state storage/read-cache)
        [pasting? set-pasting!] (uix/use-state false)
        _ (revalidate/use-revalidate {:config config :on-show set-cache!})
        {:keys [view source text]} (sync/start {:config config :cache cache :demo demo})
        on-done (fn [result]
                  (storage/write-config! (:config result))
                  (set-config! (:config result))
                  (when-let [text (:cache result)]
                    (storage/write-cache! text)
                    (set-cache! text))
                  (set-pasting! false))]
    (if (or pasting? (= view :paste))
      ($ source-view/paste-prompt {:config    config
                                   :on-done   on-done
                                   :on-cancel (when pasting? #(set-pasting! false))})
      (let [screen (library/screen text route)]
        (case (:screen screen)
          :sheet ($ sheet/sheet-screen screen ($ breadcrumb-nav {:crumbs (:breadcrumb screen)}))
          ($ grid-screen
             (cond-> screen
               (= :home (:screen screen))
               (assoc :footer ($ source-view/footer {:source  source
                                                     :on-open #(set-pasting! true)})))))))))

(defonce root
  (uix.dom/create-root (js/document.getElementById "app")))

(defn ^:export init []
  (uix.dom/render-root ($ app {:demo demo-sheets}) root))
