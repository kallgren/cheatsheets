(ns app.cursor-test
  (:require [app.cursor :as cursor]
            [cljs.test :refer [deftest is testing]]))

;; A 3-wide grid of 7 tiles:
;;   0 1 2
;;   3 4 5
;;   6
(defn- move [c dir] (cursor/move c dir 7 3))

(deftest a-dormant-cursor-wakes-on-the-first-tile
  (doseq [dir [:left :right :up :down]]
    (is (= 0 (move nil dir))))
  (is (nil? (cursor/move nil :down 0 3))))

(deftest moves-stay-inside-the-grid
  (testing "left and right stay in the row"
    (is (= 3 (move 3 :left)))
    (is (= 2 (move 2 :right)))
    (is (= 5 (move 4 :right)))
    (is (= 6 (move 6 :right))))
  (testing "up and down move a whole row"
    (is (= 1 (move 4 :up)))
    (is (= 1 (move 1 :up)))
    (is (= 4 (move 1 :down)))
    (is (= 6 (move 6 :down)))))

(deftest down-onto-a-short-last-row-lands-on-its-last-tile
  (is (= 6 (move 5 :down)))
  (is (= 6 (move 4 :down))))

(deftest a-cursor-past-a-shrunk-grid-is-pulled-back
  (is (= 6 (move 9 :right))))

(def tiles [{:href "#/cleaning"} {:href "#/laundry"} {:href "#/städning"}])

(deftest going-up-lands-on-the-tile-you-came-from
  (is (= 1 (cursor/landing ["laundry" "towels"] ["laundry"] [{:href "#/laundry/sheets"} {:href "#/laundry/towels"}])))
  (is (= 1 (cursor/landing ["laundry"] [] tiles)))
  (is (= 2 (cursor/landing ["städning"] [] tiles)))
  (is (= 1 (cursor/landing ["laundry" "towels"] [] tiles))))

(deftest anything-else-lands-on-the-first-tile
  (is (= 0 (cursor/landing [] ["laundry"] tiles)))
  (is (= 0 (cursor/landing ["cleaning"] ["laundry"] tiles)))
  (is (= 0 (cursor/landing ["gone"] [] tiles))))
