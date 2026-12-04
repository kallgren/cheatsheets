(ns app.fetch)

(defn fetch-text [url]
  (-> (js/fetch url)
      (.then (fn [res]
               (if (.-ok res)
                 (.then (.text res) (fn [text] {:ok? true :text text}))
                 {:ok? false :error :http :status (.-status res)})))
      (.catch (fn [e]
                (js/console.warn "cheatsheets: fetch failed" e)
                {:ok? false :error :network}))))
