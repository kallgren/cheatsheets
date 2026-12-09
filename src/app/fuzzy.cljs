(ns app.fuzzy
  "Fuzzy matching of a typed query against Cheat Sheet names.")

(defn code-points
  "The text split into code points, so emoji count as one character."
  [s]
  (vec (js/Array.from s)))

(defn- fold [c]
  (-> (.normalize c "NFD")
      (.replace (js/RegExp. "\\p{M}" "gu") "")
      (.toLowerCase)))

(defn- word-char? [c]
  (and c (.test (js/RegExp. "[\\p{L}\\p{N}]" "u") c)))

(defn- word-start? [cs i]
  (and (word-char? (nth cs i))
       (or (zero? i) (not (word-char? (nth cs (dec i)))))))

(defn- match-from
  "Matches the query greedily starting at index `start`. Returns the matched
  indices, or nil when the query does not fit."
  [folded query start]
  (loop [i start, q query, indices []]
    (cond
      (empty? q) indices
      (>= i (count folded)) nil
      (= (first q) (nth folded i)) (recur (inc i) (rest q) (conj indices i))
      :else (recur (inc i) q indices))))

(defn- score
  "Rewards matches at word starts and runs of adjacent characters; penalises
  characters skipped before and between matches."
  [cs indices]
  (reduce + (- (+ (first indices)
                  (- (peek indices) (first indices) (dec (count indices)))))
          (map-indexed (fn [n i]
                         (+ 1
                            (if (word-start? cs i) 8 0)
                            (if (and (pos? n) (= i (inc (nth indices (dec n))))) 5 0)))
                       indices)))

(defn match
  "Scores `text` against `query`. Returns {:score n :indices [..]} with the
  matched code-point indices, or nil when the query's characters do not all
  appear in order. Case and accents are ignored, and so is whitespace in the
  query."
  [query text]
  (let [q      (vec (remove #(re-matches #"\s" %) (mapcat (comp code-points fold) (code-points query))))
        cs     (code-points text)
        folded (mapv fold cs)]
    (if (empty? q)
      {:score 0 :indices []}
      (->> (range (count folded))
           (filter #(= (first q) (nth folded %)))
           (keep #(match-from folded q %))
           (map (fn [indices] {:score (score cs indices) :indices indices}))
           (reduce (fn [best m] (if (or (nil? best) (> (:score m) (:score best))) m best))
                   nil)))))

(defn search
  "Items whose :name matches the query, best first, each with its :indices.
  Ties keep the items' original order."
  [query items]
  (->> items
       (keep-indexed (fn [n item]
                       (when-let [{:keys [score indices]} (match query (:name item))]
                         [(- score) n (assoc item :indices indices)])))
       (sort-by (juxt first second))
       (mapv last)))
