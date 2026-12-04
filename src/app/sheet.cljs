(ns app.sheet
  (:require ["marked" :refer [marked]]
            [uix.core :refer [defui $]]))

(defui sheet-screen [{:keys [title body children]}]
  ($ :main {:class "page p-4 sm:p-6"}
     ($ :article {:class "sheet"}
        children
        ($ :h1 {:class "sheet-title"} title)
        ($ :div {:class "sheet-body"
                 :dangerouslySetInnerHTML #js {:__html (.parse marked body)}}))))
