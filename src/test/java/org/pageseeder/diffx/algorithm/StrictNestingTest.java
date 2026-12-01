/*
 * Copyright (c) 2010-2026 Allette Systems (Australia)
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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.pageseeder.diffx.action.Action;
import org.pageseeder.diffx.api.DiffAlgorithm;
import org.pageseeder.diffx.api.LoadingException;
import org.pageseeder.diffx.api.Operator;
import org.pageseeder.diffx.config.TextGranularity;
import org.pageseeder.diffx.test.DOMUtils;
import org.pageseeder.diffx.test.DiffAssertions;
import org.pageseeder.diffx.test.RandomXMLFactory;
import org.pageseeder.diffx.test.TestActions;
import org.pageseeder.diffx.test.TestTokens;
import org.pageseeder.diffx.token.EndElementToken;
import org.pageseeder.diffx.token.StartElementToken;
import org.pageseeder.diffx.token.XMLToken;
import org.pageseeder.diffx.xml.NamespaceSet;
import org.pageseeder.diffx.xml.Sequence;
import org.w3c.dom.Document;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Test case for the XML algorithm with strict nesting: an element inserted or deleted holds only insertions or
 * deletions, so that each sequence's tree can be read from the output.
 */
public final class StrictNestingTest {

  private static MatrixXMLAlgorithm newAlgorithm() {
    MatrixXMLAlgorithm algorithm = new MatrixXMLAlgorithm();
    algorithm.setStrictNesting(true);
    return algorithm;
  }

  /**
   * A matched element whose parent differs in the two sequences: by default its parent is the inserted element in the
   * output, and the element that holds it in the other sequence (deleted) is written inside the inserted one.
   */
  @Test
  public void testMatchedElementWithAnotherParent() throws LoadingException {
    String xmlA = "<p><r><rPr><b/></rPr><d/></r></p>";
    String xmlB = "<p><pPr><s/><rPr><b/></rPr></pPr></p>";
    assertStrictDiffOK(xmlA, xmlB);
    assertStrictDiffOK(xmlB, xmlA);
  }

  /**
   * An element inserted beside one deleted, both holding the same content.
   */
  @Test
  public void testSameContentInAnotherElement() throws LoadingException {
    String xmlA = "<body><table><row><cell><p>Same text here</p></cell></row></table></body>";
    String xmlB = "<body><p>Same text here</p><list><item>other</item></list></body>";
    assertStrictDiffOK(xmlA, xmlB);
    assertStrictDiffOK(xmlB, xmlA);
  }

  @Test
  public void testRandomXML() throws LoadingException {
    RandomXMLFactory factory = new RandomXMLFactory();
    for (int i = 0; i < 200; i++) {
      Document docA = factory.getRandomXML(4, 4);
      Document docB = factory.vary(docA, .3);
      assertStrictDiffOK(DOMUtils.toString(docA, true), DOMUtils.toString(docB, true));
    }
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

  // helpers
  // --------------------------------------------------------------------------

  private static void assertStrictDiffOK(String xmlA, String xmlB) throws LoadingException {
    Sequence seqA = TestTokens.loadSequence(xmlA, TextGranularity.SPACE_WORD);
    Sequence seqB = TestTokens.loadSequence(xmlB, TextGranularity.SPACE_WORD);
    NamespaceSet namespaces = NamespaceSet.merge(seqA.getNamespaces(), seqB.getNamespaces());
    List<Action<XMLToken>> actions = TestActions.diffToActions(newAlgorithm(), seqA.tokens(), seqB.tokens());
    try {
      DiffAssertions.assertIsCorrect(seqA, seqB, actions);
      DiffAssertions.assertIsWellFormedXML(actions, namespaces);
      assertStrictlyNested(actions);
    } catch (AssertionError ex) {
      System.err.println("A: " + xmlA);
      System.err.println("B: " + xmlB);
      System.err.println("Actions: " + actions);
      throw ex;
    }
  }

  /**
   * Inside an element inserted or deleted, every token up to its end has the same operator.
   */
  private static void assertStrictlyNested(List<Action<XMLToken>> actions) {
    Deque<Operator> open = new ArrayDeque<>();
    for (Action<XMLToken> action : actions) {
      for (XMLToken token : action.tokens()) {
        if (token instanceof EndElementToken) {
          Assertions.assertEquals(open.pop(), action.operator(), "end of " + token);
          continue;
        }
        Operator current = open.peek();
        if (current != null && current != Operator.MATCH) {
          Assertions.assertEquals(current, action.operator(), token + " inside an element with another operator");
        }
        if (token instanceof StartElementToken) open.push(action.operator());
      }
    }
  }

}
