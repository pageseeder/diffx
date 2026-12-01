/*
 * Copyright 2010-2015 Allette Systems (Australia)
 * http://www.allette.com.au
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.pageseeder.diffx.algorithm;

import org.jspecify.annotations.Nullable;
import org.pageseeder.diffx.action.Operation;
import org.pageseeder.diffx.api.DiffHandler;
import org.pageseeder.diffx.api.Equality;
import org.pageseeder.diffx.api.Operator;
import org.pageseeder.diffx.handler.DiffFilter;
import org.pageseeder.diffx.token.AttributeToken;
import org.pageseeder.diffx.token.EndElementToken;
import org.pageseeder.diffx.token.StartElementToken;
import org.pageseeder.diffx.token.XMLToken;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Maintains the state of open and closed elements during the processing the Diff-X
 * algorithm.
 *
 * <p>This class has two purposes, first to provide an object more specialized
 * than the generic lists and stack for use by the DiffX algorithms. Second, to delegate
 * some complexity to the algorithm.
 *
 * <p>This class has several methods that are similar to <code>List</code> interface
 * but does not implement it.
 *
 * <p>This class is not synchronized and is not meant to be serializable.
 *
 * @author Christophe Lauret
 *
 * @version 1.3.0
 * @since 0.7.0
 */
public final class ElementStackFilter extends DiffFilter<XMLToken> {

  /**
   * The stack of open elements.
   */
  private final Deque<Operation<StartElementToken>> elements;

  private final Equality<XMLToken> eq;

  /**
   * Whether an element inserted or deleted holds only insertions or deletions (see {@link #setStrictNesting(boolean)}).
   */
  private boolean strictNesting = false;

  /**
   * Constructs a new ElementStackFilter with a specified target handler.
   *
   * @param target The target handler that will be used to process XML tokens.
   * @param eq The strategy to compare elements for equality.
   */
  public ElementStackFilter(DiffHandler<XMLToken> target, Equality<XMLToken> eq) {
    super(target);
    this.elements = new ArrayDeque<>(16);
    this.eq = eq;
  }

  /**
   * Constructs a new ElementStackFilter with a specified target handler.
   *
   * @param target The target handler that will be used to process XML tokens.
   */
  public ElementStackFilter(DiffHandler<XMLToken> target) {
    super(target);
    this.elements = new ArrayDeque<>(16);
    this.eq = XMLToken::equals;
  }

  /**
   * Set whether an element inserted or deleted holds only insertions or deletions, until it closes.
   *
   * <p>By default, a token may be matched inside an inserted or deleted element, and a deleted element opened inside an
   * inserted one (or the converse). The output is then a single tree that is not the tree of either sequence: a matched
   * element's parent is not the same element in both, and a deleted element sits inside an inserted one. With strict
   * nesting, inside an inserted element only insertions are allowed until it closes, and inside a deleted one only
   * deletions, so each sequence's tree can be read from the output by dropping the other's elements.</p>
   *
   * @param strictNesting <code>true</code> for strict nesting; <code>false</code> (the default) otherwise.
   */
  public void setStrictNesting(boolean strictNesting) {
    this.strictNesting = strictNesting;
  }

  /**
   * @return the depth of the elements
   */
  public int depth() {
    return this.elements.size();
  }

  /**
   * Tests if this list has no elements.
   *
   * @return <code>true</code> if this list has no elements;
   * <code>false</code> otherwise.
   */
  public boolean isEmpty() {
    return this.elements.isEmpty();
  }

  /**
   * Returns the current open element.
   *
   * @return The current open element; or <code>null</code> if none.
   */
  public @Nullable Operation<StartElementToken> current() {
    return this.elements.peek();
  }

  /**
   * Updates the state from the specified token.
   *
   * <p>If the token is a START_ELEMENT token, it is pushed into the stack along with the corresponding operation.</p>
   *
   * <p>If the token is an END_ELEMENT token, it is popped from the stack.</p>
   *
   * @param token    The deleted token.
   * @param operator The corresponding operator
   */
  @Override
  public void handle(Operator operator, XMLToken token) {
    this.target.handle(operator, token);
    if (token instanceof StartElementToken) {
      this.elements.push(new Operation<>(operator, (StartElementToken) token));
    } else if (token instanceof EndElementToken) {
      this.elements.pop();
    }
  }

  /**
   * Indicates whether the specified operation is allowed.
   *
   * <p>It is allowed if:</p>
   * <ul>
   *   <li>The token is not an END_ELEMENT token type (with strict nesting, inside an inserted or deleted element, only
   *   if its operator is that element's)</li>
   *   <li>OR the token is an END_ELEMENT token that matches the last START_ELEMENT token and operator</li>
   * </ul>
   *
   * @param operator The operator to check
   * @param token The token to check.
   *
   * @return <code>true</code> if it matches the current element;
   * <code>false</code> otherwise.
   */
  public boolean isAllowed(Operator operator, XMLToken token) {
    // Only check for end element tokens (unless strict nesting)
    if (!(token instanceof EndElementToken)) {
      if (!this.strictNesting) return true;
      // inside an element inserted or deleted, only that operation until it closes
      Operation<StartElementToken> current = this.current();
      return current == null || current.operator() == Operator.MATCH || current.operator() == operator;
    }
    // Check that it matches the start element
    StartElementToken start = ((EndElementToken) token).getStartElement();
    return matchCurrent(operator, start);
  }

  /**
   * Indicates whether the specified token is a close element that
   * matches the name and URI of the current open element.
   *
   * @param operator The token to check.
   * @param start    The token to check.
   *
   * @return <code>true</code> if it matches the current element;
   * <code>false</code> otherwise.
   */
  public boolean matchCurrent(Operator operator, StartElementToken start) {
    Operation<StartElementToken> current = this.current();
    if (current == null) return false;
    return operator == current.operator() && this.eq.equals(start, current.token());
  }

  /**
   * Indicates whether the first specified token has priority over the second element.
   * <p>
   * It only seems to be the case when the algorithm has the choice between an attribute and another
   * element.
   *
   * @param token1 The token assumed to have priority.
   * @param token2 The other token.
   *
   * @return <code>true</code> if first specified token has priority over the second element;
   * <code>false</code> otherwise.
   */
  @SuppressWarnings("BooleanMethodIsAlwaysInverted")
  public boolean hasPriorityOver(XMLToken token1, XMLToken token2) {
    return token1 instanceof AttributeToken
        && !(token2 instanceof AttributeToken)
        && !isEmpty();
  }

  /**
   * Removes all the elements from this list.
   */
  public void clear() {
    this.elements.clear();
  }

}
