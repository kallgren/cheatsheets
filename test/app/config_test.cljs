(ns app.config-test
  (:require [cljs.test :refer [deftest is]]
            [app.config :as config]))

(deftest a-gist-page-url-reduces-to-the-raw-latest-cheatsheets-url
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "https://gist.github.com/me/abc123"))))

(deftest a-raw-latest-url-stays-the-raw-latest-cheatsheets-url
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"))))

(deftest a-raw-url-pinned-to-a-commit-hash-reduces-to-the-raw-latest-url
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url
          "https://gist.githubusercontent.com/me/abc123/raw/0f1e2d3c4b5a69788796a5b4c3d2e1f0a9b8c7d6/cheatsheets.md"))))

(deftest trailing-slashes-are-ignored
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "https://gist.github.com/me/abc123//")))
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "https://gist.githubusercontent.com/me/abc123/raw/"))))

(deftest surrounding-whitespace-from-a-paste-is-ignored
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "  https://gist.github.com/me/abc123\n"))))

(deftest a-pasted-url-without-a-scheme-still-reduces-to-the-raw-latest-url
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "gist.github.com/me/abc123")))
  (is (= "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
         (config/raw-url "gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"))))

(deftest a-url-that-is-not-a-gist-has-no-raw-url
  (is (nil? (config/raw-url "https://example.com/me/abc123")))
  (is (nil? (config/raw-url "gist.github.com/me")))
  (is (nil? (config/raw-url "notgist.github.com/me/abc123")))
  (is (nil? (config/raw-url "https://gist.github.com/me")))
  (is (nil? (config/raw-url "")))
  (is (nil? (config/raw-url nil))))

(deftest reading-a-blob-gives-the-gist-url-and-demo-choice
  (is (= {:gist-url "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
          :demo?    false}
         (config/parse
          "{\"gistUrl\":\"https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md\",\"demo\":false}")))
  (is (= {:demo? true} (config/parse "{\"demo\":true}"))))

(deftest reading-a-blob-ignores-unknown-keys
  (is (= {:demo? true}
         (config/parse "{\"demo\":true,\"theme\":\"dark\",\"gistId\":\"abc\"}"))))

(deftest reading-a-blob-drops-values-of-the-wrong-type
  (is (= {} (config/parse "{\"gistUrl\":42,\"demo\":\"yes\"}"))))

(deftest reading-a-missing-or-broken-blob-gives-an-empty-config
  (is (= {} (config/parse nil)))
  (is (= {} (config/parse "")))
  (is (= {} (config/parse "{\"demo\": tru")))
  (is (= {} (config/parse "[true]"))))

(deftest a-written-blob-reads-back-as-the-same-config
  (let [c {:gist-url "https://gist.githubusercontent.com/me/abc123/raw/cheatsheets.md"
           :demo?    false}]
    (is (= c (config/parse (config/serialize c))))))

(deftest writing-a-blob-leaves-out-unknown-keys
  (is (= "{\"demo\":true}" (config/serialize {:demo? true :route "#/x"}))))
