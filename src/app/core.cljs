(ns app.core
  (:require [app.library :as library]
            [app.source-sync :as sync]
            [app.source-view :as source-view]
            [app.storage :as storage]
            [shadow.resource :as rc]
            [uix.core :as uix :refer [defui $]]
            [uix.dom]))

(def demo-sheets (rc/inline "app/demo-content.md"))

(defui tile [{:keys [name]}]
  ($ :div {:class "tile"}
     ($ :span {:class "tile-label"} name)))

(defui home [{:keys [tiles footer]}]
  ($ :main {:class "page p-4 sm:p-6"}
     ($ :h1 {:class "sr-only"} "Cheatsheets")
     ($ :div {:class "tile-grid"}
        (map-indexed (fn [i t] ($ tile (assoc t :key i))) tiles))
     footer))

(defui app [{:keys [demo]}]
  (let [[config set-config!] (uix/use-state storage/read-config)
        [cache set-cache!] (uix/use-state storage/read-cache)
        [pasting? set-pasting!] (uix/use-state false)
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
      ($ home (assoc (library/screen text [])
                     :footer ($ source-view/footer {:source  source
                                                    :on-open #(set-pasting! true)}))))))

(defonce root
  (uix.dom/create-root (js/document.getElementById "app")))

(defn ^:export init []
  (uix.dom/render-root ($ app {:demo demo-sheets}) root))
