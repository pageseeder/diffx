/*
 * Copyright (c) 2010-2021 Allette Systems (Australia)
 *    http://www.allette.com.au
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.pageseeder.diffx.algorithm;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.pageseeder.diffx.api.DiffAlgorithm;
import org.pageseeder.diffx.test.TestTokens;
import org.pageseeder.diffx.token.XMLToken;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test case for the default XML algorithm.
 *
 * @author Christophe Lauret
 *
 * @version 1.3.2
 * @since 0.9.0
 */
public final class MatrixXMLAlgorithmTest {

  private MatrixXMLAlgorithm newAlgorithm() {
    return new MatrixXMLAlgorithm();
  }

  @Nested
  public class GeneralDiff extends BasicGeneralDiffTest {
    @Override
    public DiffAlgorithm<XMLToken> getDiffAlgorithm() {
      return newAlgorithm();
    }
  }

  @Nested
  public class RandomGeneralDiff extends RandomGeneralDiffTest {
    @Override
    public DiffAlgorithm<XMLToken> getDiffAlgorithm() {
      return newAlgorithm();
    }
  }

  @Nested
  public class BasicXMLDiff extends BasicXMLDiffTest {
    @Override
    public DiffAlgorithm<XMLToken> getDiffAlgorithm() {
      return newAlgorithm();
    }
  }

  @Nested
  public class EqualityDiff extends BasicEqualityAlgorithmTest {

    EqualityDiff() {
      super(MatrixXMLAlgorithm::new);
    }

    @Override
    public DiffAlgorithm<XMLToken> getDiffAlgorithm() {
      return newAlgorithm();
    }
  }

  @Nested
  public class ConsistentDiff extends ConsistentOutputTest {
    @Override
    public DiffAlgorithm<XMLToken> getDiffAlgorithm() {
      return newAlgorithm();
    }
  }


  @Test
  public void testDiffComputableWithinThreshold() {
    MatrixXMLAlgorithm algorithm = newAlgorithm();
    algorithm.setThreshold(25);
    assertTrue(algorithm.isDiffComputable(words("a", 5), words("b", 5)));
  }

  @Test
  public void testDiffNotComputableOverThreshold() {
    MatrixXMLAlgorithm algorithm = newAlgorithm();
    algorithm.setThreshold(24);
    assertFalse(algorithm.isDiffComputable(words("a", 5), words("b", 5)));
  }

  @Test
  public void testDiffComputableAfterSlicing() {
    // 22 x 22 tokens, 20 of them common at the start: 2 x 2 left to compare once sliced
    List<XMLToken> from = words("x", 20);
    from.addAll(words("a", 2));
    List<XMLToken> to = words("x", 20);
    to.addAll(words("b", 2));
    MatrixXMLAlgorithm algorithm = newAlgorithm();
    algorithm.setThreshold(10);
    assertTrue(algorithm.isDiffComputable(from, to));
    algorithm.setSlice(false);
    assertFalse(algorithm.isDiffComputable(from, to));
  }

  @Test
  public void testDiffComputableBeyondIntRange() {
    // 50,000 x 50,000 comparisons: more than an int holds
    List<XMLToken> from = words("a", 50_000);
    List<XMLToken> to = words("b", 50_000);
    MatrixXMLAlgorithm algorithm = newAlgorithm();
    assertFalse(algorithm.isDiffComputable(from, to));
    assertThrows(DataLengthException.class, () -> algorithm.diff(from, to, (operator, token) -> {}));
  }

  private static List<XMLToken> words(String prefix, int count) {
    String[] words = new String[count];
    for (int i = 0; i < count; i++) words[i] = prefix + i;
    return new ArrayList<>(TestTokens.toTextTokens(words));
  }

}
