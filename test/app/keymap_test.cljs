(ns app.keymap-test
  (:require [app.keymap :as keymap]
            [cljs.test :refer [deftest is testing]]))

(deftest key-of-resolves-a-binding-to-its-key
  (is (= "h" (keymap/key-of :move-left)))
  (is (= "j" (keymap/key-of :move-down)))
  (is (= "k" (keymap/key-of :move-up)))
  (is (= "l" (keymap/key-of :move-right)))
  (is (= "o" (keymap/key-of :open)))
  (is (= "?" (keymap/key-of :help))))

(deftest every-plain-key-is-bound-once
  (testing "no two single-key bindings claim the same key"
    (let [keys (map :key (remove :modifier? keymap/bindings))]
      (is (= (count keys) (count (distinct keys)))))))

(deftest every-binding-is-renderable
  (doseq [b keymap/bindings]
    (is (keyword? (:id b)))
    (is (seq (:key b)))
    (is (seq (:desc b)))))

(deftest every-binding-sits-in-a-known-group-and-no-group-is-empty
  (let [group-ids (set (map :id keymap/groups))
        used      (set (map :group keymap/bindings))]
    (is (every? group-ids used))
    (is (every? used group-ids))))
