(ns app.route-test
  (:require [cljs.test :refer [deftest is]]
            [app.route :as route]))

(deftest hashes-parse-into-routes
  (is (= [] (route/hash->route "")))
  (is (= [] (route/hash->route "#/")))
  (is (= ["städning"] (route/hash->route "#/städning")))
  (is (= ["städning" "kök"] (route/hash->route "#/st%C3%A4dning/k%C3%B6k/")))
  (is (= ["%E0%A4%A"] (route/hash->route "#/%E0%A4%A")))
  (is (= ["städning"] (route/hash->route "#/sta\u0308dning"))))

(deftest routes-render-back-into-hashes-that-parse-the-same
  (is (= "#/" (route/route->hash [])))
  (is (= ["städning" "kök"]
         (route/hash->route (route/route->hash ["städning" "kök"])))))

(deftest up-goes-from-sheet-to-category-to-home
  (is (= ["cleaning"] (route/up ["cleaning" "kitchen"])))
  (is (= [] (route/up ["cleaning"])))
  (is (= [] (route/up []))))
