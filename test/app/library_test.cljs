(ns app.library-test
  (:require [cljs.test :refer [deftest is]]
            [app.library :as library]))

(deftest home-screen-shows-one-tile-per-category
  (is (= {:screen :home
          :breadcrumb []
          :tiles  [{:name "🧹 Cleaning" :href "#/cleaning"}
                   {:name "Washing" :href "#/washing"}]}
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
  (is (= ["Admin"]
         (map :name (:tiles (library/screen "# Empty\nJust prose.\n# Admin\n## Taxes\nFile them.\n# Also empty\n"
                                            []))))))

(defn- home-hrefs [text]
  (map :href (:tiles (library/screen text []))))

(deftest slugs-collapse-whitespace-runs-into-one-dash
  (is (= ["#/deep-clean-weekly"]
         (home-hrefs "#   Deep \t clean   weekly  \n## A\n"))))

(deftest slugs-collapse-punctuation-runs-and-strip-edge-dashes
  (is (= ["#/bills-taxes-misc"]
         (home-hrefs "# --Bills & Taxes!! (misc.)\n## A\n"))))

(deftest slugs-drop-emoji
  (is (= ["#/cleaning-day"]
         (home-hrefs "# 🧹 Cleaning 🧽 Day ✨\n## A\n"))))

(deftest slugs-keep-swedish-letters-and-lowercase-them
  (is (= ["#/städning" "#/kök-och-tvätt"]
         (home-hrefs "# Städning\n## A\n# KÖK och Tvätt\n## B\n"))))

(deftest headings-with-nothing-left-fall-back-to-their-1-based-position
  (is (= ["#/washing" "#/2" "#/3"]
         (home-hrefs "# Washing\n## A\n# 🧹✨\n## B\n# ?!\n## C\n"))))

(def two-categories
  (str "# 🧹 Städning\n## Kök\nWipe.\n## Bad & dusch\nScrub.\n## 🧽\nSponge.\n"
       "# Washing\n## Towels\n60 degrees.\n"))

(deftest category-route-shows-its-cheat-sheet-tiles-in-document-order
  (is (= {:screen     :category
          :title      "🧹 Städning"
          :breadcrumb [{:name "Home" :href "#/"} {:name "🧹 Städning"}]
          :tiles      [{:name "Kök" :href "#/städning/kök"}
                       {:name "Bad & dusch" :href "#/städning/bad-dusch"}
                       {:name "🧽" :href "#/städning/3"}]}
         (library/screen two-categories ["städning"]))))

(deftest category-route-resolves-a-position-slug
  (is (= ["Wool"]
         (map :name (:tiles (library/screen "# Washing\n## Towels\n# 🧺\n## Wool\n" ["2"]))))))

(deftest unknown-category-route-renders-home
  (is (= (library/screen two-categories [])
         (library/screen two-categories ["nope"]))))

(deftest sheet-route-shows-its-body-with-a-breadcrumb-to-home-and-its-category
  (is (= {:screen     :sheet
          :title      "Bad & dusch"
          :body       "Scrub."
          :breadcrumb [{:name "Home" :href "#/"}
                       {:name "🧹 Städning" :href "#/städning"}
                       {:name "Bad & dusch"}]}
         (library/screen two-categories ["städning" "bad-dusch"]))))

(deftest unresolvable-deeper-routes-render-home
  (is (= :home (:screen (library/screen two-categories ["städning" "nope"]))))
  (is (= :home (:screen (library/screen two-categories ["städning" "kök" "extra"])))))

(deftest duplicate-category-slugs-resolve-to-the-first-in-document-order
  (is (= ["First"]
         (map :name (:tiles (library/screen "# Cleaning\n## First\n# cleaning!\n## Second\n"
                                            ["cleaning"]))))))

(deftest duplicate-cheat-sheet-slugs-resolve-to-the-first-in-document-order
  (is (= "First body."
         (:body (library/screen "# Cleaning\n## Kitchen\nFirst body.\n## kitchen!\nSecond body.\n"
                                ["cleaning" "kitchen"])))))

(deftest hashes-parse-into-routes
  (is (= [] (library/hash->route "")))
  (is (= [] (library/hash->route "#/")))
  (is (= ["städning"] (library/hash->route "#/städning")))
  (is (= ["städning" "kök"] (library/hash->route "#/st%C3%A4dning/k%C3%B6k/")))
  (is (= ["%E0%A4%A"] (library/hash->route "#/%E0%A4%A")))
  (is (= ["städning"] (library/hash->route "#/sta\u0308dning"))))
