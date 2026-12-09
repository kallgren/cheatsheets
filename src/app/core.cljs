(ns app.core
  (:require [app.cursor :as cursor]
            [app.finder :as finder]
            [app.help :as help]
            [app.hotkeys :as hotkeys]
            [app.library :as library]
            [app.revalidate :as revalidate]
            [app.router :as router]
            [app.sheet :as sheet]
            [app.source-sync :as sync]
            [app.source-view :as source-view]
            [app.state :as state]
            [shadow.resource :as rc]
            [uix.core :as uix :refer [defui $]]
            [uix.dom]))

(def demo-sheets (rc/inline "app/demo-content.md"))

(defui tile [{:keys [name href marked?]}]
  ($ :a {:class "tile" :href href :data-cursor (when marked? true)}
     ($ :span {:class "tile-label"} name)))

(defui house-icon []
  ($ :svg {:class "breadcrumb-icon" :viewBox "0 0 24 24" :fill "currentColor" :aria-hidden true}
     ($ :path {:d "M11.3 2.6a1 1 0 0 1 1.4 0l9 8.2A.7.7 0 0 1 21.2 12H19v8a1 1 0 0 1-1 1h-4v-6h-4v6H6a1 1 0 0 1-1-1v-8H2.8a.7.7 0 0 1-.5-1.2z"})))

(defui breadcrumb-nav [{:keys [crumbs]}]
  (if (seq crumbs)
    ($ :nav {:class "breadcrumb" :aria-label "Breadcrumb"}
       (map-indexed (fn [i {:keys [name href]}]
                      ($ :span {:key i :class "breadcrumb-item"}
                         (if (= href "#/")
                           ($ :a {:href href :aria-label name :title name} ($ house-icon))
                           ($ :a {:href href} name))))
                    crumbs))
    ($ :div {:class "breadcrumb" :aria-hidden true})))

(defui grid-screen [{:keys [title breadcrumb tiles mark header footer]}]
  ($ :main {:class "page flex flex-col p-4 sm:p-6"}
     ($ breadcrumb-nav {:crumbs breadcrumb})
     header
     ($ :h1 {:class "sr-only"} (or title "Cheatsheets"))
     ($ :div {:class "tile-grid"}
        (map-indexed (fn [i t] ($ tile (assoc t :key i :marked? (= i mark)))) tiles))
     footer))

(defui app [{:keys [demo]}]
  (let [route    (router/use-route)
        config   (state/use-subscribe :config)
        cache    (state/use-subscribe :cache)
        pasting? (state/use-subscribe :pasting?)
        _        (hotkeys/use-hotkeys)
        _        (revalidate/use-revalidate {:config config :on-cache state/cache!})
        {:keys [prompt? source shows text]} (sync/initial-state {:config config :cache cache :demo demo})
        screen   (library/screen text route)
        sheets   (uix/use-memo #(library/sheets text) [text])
        mark     (cursor/use-grid-cursor {:tiles (:tiles screen) :route route})]
    ($ :<>
       ($ finder/finder {:sheets sheets})
       ($ help/view)
       (case (:screen screen)
         :sheet ($ sheet/sheet-screen screen ($ breadcrumb-nav {:crumbs (:breadcrumb screen)}))
         ($ grid-screen
            (cond-> (assoc screen :mark mark)
              (= :home (:screen screen))
              (assoc :header (when (or prompt? pasting?)
                               ($ source-view/paste-prompt {:config    config
                                                            :on-done   state/connect!
                                                            :on-cancel (when pasting? state/close-prompt!)}))
                     :footer (when-not (or prompt? pasting?)
                               ($ source-view/footer {:source  source
                                                      :shows   shows
                                                      :on-open state/open-prompt!})))))))))

(defonce root
  (uix.dom/create-root (js/document.getElementById "app")))

(defn ^:export init []
  (uix.dom/render-root ($ app {:demo demo-sheets}) root))
