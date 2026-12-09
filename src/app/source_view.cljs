(ns app.source-view
  (:require [app.fetch :as fetch]
            [app.source-sync :as sync]
            [uix.core :as uix :refer [defui $]]))

(def ^:private field "rounded-xl border-2 border-edge bg-surface px-4 py-3")

(def ^:private quiet-button "text-muted underline")

(defui paste-prompt [{:keys [config on-done on-cancel]}]
  (let [[input set-input!] (uix/use-state "")
        [error set-error!] (uix/use-state nil)
        [busy? set-busy!] (uix/use-state false)
        submit (fn [e]
                 (.preventDefault e)
                 (let [{:keys [url error]} (sync/resolve-paste input)]
                   (if error
                     (set-error! error)
                     (do (set-busy! true)
                         (set-error! nil)
                         (.then (fetch/fetch-text url)
                                (fn [outcome]
                                  (let [result (sync/paste-result {:config  config
                                                                   :url     url
                                                                   :outcome outcome})]
                                    (set-busy! false)
                                    (if (:error result)
                                      (set-error! (:error result))
                                      (on-done result)))))))))]
    ($ :section {:class "mx-auto mb-6 flex w-full max-w-5xl justify-center rounded-2xl border-2 border-edge p-4 sm:p-6"}
       ($ :form {:class "flex w-full max-w-md flex-col gap-4" :on-submit submit}
          ($ :h2 {:class "text-2xl font-bold"} "Connect your Cheat Sheets")
          ($ :label {:class "flex flex-col gap-2"}
             ($ :span {:class "text-heading"}
                "Paste the URL of a gist with a cheatsheets.md file")
             ($ :input {:type             "text"
                        :input-mode       "url"
                        :auto-capitalize  "none"
                        :auto-correct     "off"
                        :spell-check      false
                        :class            (str field " text-base")
                        :placeholder      "https://gist.github.com/you/…"
                        :value            input
                        :auto-focus       (boolean on-cancel)
                        :aria-invalid     (boolean error)
                        :aria-describedby (if error "paste-error paste-hint" "paste-hint")
                        :disabled         busy?
                        :on-change        #(set-input! (.. % -target -value))}))
          ($ :p {:id "paste-hint" :class "text-sm text-muted"}
             "After you edit the gist, changes can take a few minutes to show up here.")
          (when error
            ($ :p {:id "paste-error" :role "alert" :class "text-red-800 dark:text-red-300"} error))
          ($ :button {:type     "submit"
                      :class    (str field " font-bold hover:bg-surface-hover")
                      :disabled busy?}
             (if busy? "Loading…" "Connect gist"))
          ($ :button {:type     "button"
                      :class    quiet-button
                      :disabled busy?
                      :on-click #(on-done {:config (sync/choose-demo config)})}
             "Try with demo content")
          (when on-cancel
            ($ :button {:type "button" :class quiet-button :on-click on-cancel}
               "Cancel"))))))

(defui footer [{:keys [source shows on-open]}]
  (let [open (fn [label] ($ :button {:type "button" :class "underline" :on-click on-open} label))]
    ($ :footer {:class "mt-auto self-end pt-8 pb-[env(safe-area-inset-bottom)] text-right text-sm text-muted"}
       (cond
         (= source :demo) ($ :<> "Demo content · " (open "Connect gist"))
         (= shows :demo)  ($ :<> "Demo content until your gist loads · " (open "Change source"))
         :else            (open "Change source")))))
