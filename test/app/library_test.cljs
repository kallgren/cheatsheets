(ns app.library-test
  (:require [cljs.test :refer [deftest is]]
            [app.library :as library]))

(deftest home-screen-shows-one-tile-per-category
  (is (= {:screen :home
          :tiles  [{:name "🧹 Cleaning"} {:name "Washing"}]}
         (library/screen "# 🧹 Cleaning\n## Kitchen\nWipe.\n# Washing\n## Towels\n60 degrees.\n"
                         []))))

(deftest home-tiles-follow-document-order-not-alphabetical-order
  (is (= ["Washing" "Admin" "Cleaning"]
         (map :name (:tiles (library/screen "# Washing\n## A\n# Admin\n## B\n# Cleaning\n## C\n" []))))))

(deftest text-before-the-first-category-is-ignored
  (is (= [{:name "Cleaning"
           :sheets [{:name "Kitchen" :body "Wipe."}]}]
         (library/categories "Intro prose.\n## Stray sheet\nIgnored.\n# Cleaning\n## Kitchen\nWipe.\n"))))

(deftest sheet-body-keeps-deeper-headings-until-the-next-sheet-or-category
  (is (= [{:name "Cleaning"
           :sheets [{:name "Kitchen"
                     :body "Start here.\n\n### Counters\nWipe.\n\n#### Detail\nDry."}
                    {:name "Bath" :body "Scrub."}]}
          {:name "Admin"
           :sheets [{:name "Taxes" :body ""}]}]
         (library/categories (str "# Cleaning\n"
                                  "## Kitchen\n"
                                  "Start here.\n\n### Counters\nWipe.\n\n#### Detail\nDry.\n\n"
                                  "## Bath\nScrub.\n"
                                  "# Admin\n"
                                  "## Taxes\n")))))

(deftest home-screen-drops-categories-without-cheat-sheets
  (is (= [{:name "Admin"}]
         (:tiles (library/screen "# Empty\nJust prose.\n# Admin\n## Taxes\nFile them.\n# Also empty\n"
                                 [])))))
