(ns app.fuzzy-test
  (:require [cljs.test :refer [deftest is]]
            [app.fuzzy :as fuzzy]))

(deftest query-characters-must-appear-in-order
  (is (some? (fuzzy/match "ktch" "Kitchen")))
  (is (nil? (fuzzy/match "hctk" "Kitchen"))))

(deftest match-ignores-case-accents-and-query-spaces
  (is (= [0 1] (:indices (fuzzy/match "DI" "Disk"))))
  (is (some? (fuzzy/match "tvatt" "Tvätt")))
  (is (some? (fuzzy/match "dish washer" "Dishwasher"))))

(deftest indices-count-emoji-as-one-character
  (is (= [2 3] (:indices (fuzzy/match "ki" "🧹 Kitchen")))))

(deftest match-prefers-word-starts-over-the-first-occurrence
  (is (= [6] (:indices (fuzzy/match "t" "Bath, towels")))))

(deftest search-ranks-tighter-matches-first-and-drops-misses
  (is (= ["Towels" "To-do: wash"]
         (map :name (fuzzy/search "tow" [{:name "Hot water"}
                                         {:name "To-do: wash"}
                                         {:name "Towels"}])))))

(deftest empty-query-keeps-every-item-in-order
  (is (= ["B" "A"] (map :name (fuzzy/search "" [{:name "B"} {:name "A"}])))))
