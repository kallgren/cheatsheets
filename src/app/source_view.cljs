(ns app.source-view
  (:require [app.fetch :as fetch]
            [app.source-sync :as sync]
            [uix.core :as uix :refer [defui $]]))

(defui paste-prompt [{:keys [config on-done on-cancel]}]
  (let [[input set-input!] (uix/use-state "")
        [error set-error!] (uix/use-state nil)
        [busy? set-busy!] (uix/use-state false)
        submit (fn [e]
                 (.preventDefault e)
                 (let [{:keys [fetch error]} (sync/paste-target input)]
                   (if error
                     (set-error! error)
                     (do (set-busy! true)
                         (set-error! nil)
                         (.then (fetch/fetch-text fetch)
                                (fn [outcome]
                                  (let [result (sync/paste-result {:config  config
                                                                   :url     fetch
                                                                   :outcome outcome})]
                                    (set-busy! false)
                                    (if (:error result)
                                      (set-error! (:error result))
                                      (on-done result)))))))))]
    ($ :main {:class "page flex flex-col items-center justify-center p-6"}
       ($ :form {:class "flex w-full max-w-md flex-col gap-4" :on-submit submit}
          ($ :h1 {:class "text-2xl font-bold"} "Cheatsheets")
          ($ :label {:class "flex flex-col gap-2"}
             ($ :span {:class "text-heading"}
                "Paste the URL of a gist with a cheatsheets.md file")
             ($ :input {:type          "url"
                        :class         "rounded-xl border-2 border-edge bg-surface px-4 py-3 text-base"
                        :placeholder   "https://gist.github.com/you/…"
                        :value         input
                        :auto-focus    true
                        :aria-invalid  (boolean error)
                        :aria-describedby (when error "paste-error")
                        :disabled      busy?
                        :on-change     #(set-input! (.. % -target -value))}))
          (when error
            ($ :p {:id "paste-error" :role "alert" :class "text-red-800"} error))
          ($ :button {:type     "submit"
                      :class    "rounded-xl border-2 border-edge bg-surface px-4 py-3 font-bold hover:bg-surface-hover"
                      :disabled busy?}
             (if busy? "Loading…" "Connect gist"))
          ($ :button {:type     "button"
                      :class    "text-muted underline"
                      :disabled busy?
                      :on-click #(on-done {:config (sync/choose-demo config)})}
             "Try with demo content")
          (when on-cancel
            ($ :button {:type "button" :class "text-muted underline" :on-click on-cancel}
               "Cancel"))))))

(defui footer [{:keys [source on-open]}]
  ($ :footer {:class "mt-8 text-center text-sm text-muted"}
     (if (= source :gist)
       ($ :button {:type "button" :class "underline" :on-click on-open} "Change source")
       ($ :<>
          "Demo content · "
          ($ :button {:type "button" :class "underline" :on-click on-open} "Connect gist")))))
