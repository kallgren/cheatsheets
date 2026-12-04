(ns app.source-sync-test
  (:require [cljs.test :refer [deftest is]]
            [app.source-sync :as sync]))

(def raw "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md")

(def sheets "# Cleaning\n## Kitchen\nWipe.\n")

(deftest a-pasted-url-that-loads-categories-saves-the-url-and-caches-the-text
  (is (= {:config {:gist-url raw}
          :cache  sheets}
         (sync/paste-result {:config  {:demo? true}
                             :url     raw
                             :outcome {:ok? true :text sheets}}))))

(defn- pasting [outcome]
  (sync/paste-result {:config {:demo? true} :url raw :outcome outcome}))

(deftest a-network-failure-returns-an-error-and-saves-nothing
  (let [result (pasting {:ok? false :error :network})]
    (is (string? (:error result)))
    (is (= #{:error} (set (keys result))))))

(deftest a-missing-file-returns-an-error-naming-the-status-and-saves-nothing
  (let [result (pasting {:ok? false :error :http :status 404})]
    (is (re-find #"404" (:error result)))
    (is (= #{:error} (set (keys result))))))

(deftest a-file-without-any-category-returns-an-error-and-saves-nothing
  (let [result (pasting {:ok? true :text "Just prose.\n## Orphan sheet\nNo category.\n"})]
    (is (string? (:error result)))
    (is (= #{:error} (set (keys result))))))

(deftest a-category-without-sheets-does-not-count-as-a-category
  (is (= #{:error} (set (keys (pasting {:ok? true :text "# Empty\n"}))))))

(def demo "# Demo\n## Sheet\nBody.\n")

(deftest with-no-config-the-paste-prompt-shows
  (is (= {:view :paste} (sync/start {:config {} :cache nil :demo demo}))))

(deftest with-demo-chosen-the-demo-sheets-show
  (is (= {:view :home :source :demo :text demo}
         (sync/start {:config {:demo? true} :cache sheets :demo demo}))))

(deftest with-a-gist-connected-the-cached-text-shows
  (is (= {:view :home :source :gist :text sheets}
         (sync/start {:config {:gist-url raw} :cache sheets :demo demo}))))

(deftest with-a-gist-connected-but-no-cache-the-demo-sheets-show
  (is (= {:view :home :source :gist :text demo}
         (sync/start {:config {:gist-url raw} :cache nil :demo demo}))))

(deftest choosing-demo-content-remembers-the-choice-and-drops-any-gist
  (is (= {:demo? true} (sync/choose-demo {:gist-url raw}))))

(deftest a-pasted-gist-url-is-fetched-at-its-raw-latest-url
  (is (= {:fetch raw} (sync/paste-target "https://gist.github.com/me/abc123/"))))

(deftest a-pasted-non-gist-url-is-an-error-and-is-not-fetched
  (let [result (sync/paste-target "https://example.com/cheatsheets.md")]
    (is (string? (:error result)))
    (is (= #{:error} (set (keys result))))))

(def fresh "# Washing\n## Towels\n60 degrees.\n")

(defn- revalidating [outcome]
  (sync/revalidate {:config {:gist-url raw} :url raw :outcome outcome}))

(deftest a-background-fetch-with-categories-replaces-the-shown-text-and-the-cache
  (is (= {:show fresh :cache fresh}
         (revalidating {:ok? true :text fresh}))))

(defn- kept-and-logged? [decision]
  (and (= #{:log} (set (keys decision))) (string? (:log decision))))

(deftest a-background-network-failure-keeps-the-shown-text-and-cache-and-logs
  (is (kept-and-logged? (revalidating {:ok? false :error :network}))))

(deftest a-background-404-keeps-the-shown-text-and-cache-and-logs-the-status
  (let [decision (revalidating {:ok? false :error :http :status 404})]
    (is (kept-and-logged? decision))
    (is (re-find #"404" (:log decision)))))

(deftest a-background-fetch-without-any-category-keeps-the-shown-text-and-cache-and-logs
  (is (kept-and-logged? (revalidating {:ok? true :text "Just prose.\n# Empty\n"}))))

(deftest a-connected-gist-is-revalidated-at-its-url
  (is (= raw (sync/revalidate-url {:gist-url raw}))))

(deftest demo-content-or-no-source-is-never-revalidated
  (is (nil? (sync/revalidate-url {:demo? true})))
  (is (nil? (sync/revalidate-url {}))))

(deftest a-background-fetch-for-a-source-no-longer-connected-is-ignored
  (let [other "https://gist.githubusercontent.com/me/other/raw/cheatsheets.md"]
    (is (= {} (sync/revalidate {:config  {:gist-url other}
                                :url     raw
                                :outcome {:ok? true :text fresh}})))
    (is (= {} (sync/revalidate {:config  {:demo? true}
                                :url     raw
                                :outcome {:ok? true :text fresh}})))))
