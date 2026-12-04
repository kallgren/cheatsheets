(ns app.sheet
  (:require ["marked" :refer [marked]]
            [uix.core :refer [defui $]]))

(defui sheet-screen [{:keys [title body children]}]
  ($ :main {:class "page flex flex-col p-4 sm:p-6"}
     children
     ($ :article {:class "sheet"}
        ($ :h1 {:class "page-title"} title)
        ($ :div {:class "sheet-body"
                 :dangerouslySetInnerHTML #js {:__html (.parse marked body)}}))))
