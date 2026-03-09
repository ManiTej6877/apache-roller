/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  The ASF licenses this file to You
 * under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.  For additional information regarding
 * copyright in this work, please see the NOTICE file in the top level
 * directory of this distribution.
 */

package org.apache.roller.weblogger.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Contains the sanitizing results.
 * html is the sanitized html encoded  ready to be printed. Unaccepted tag are encode, text inside tag is always encoded    MUST BE USED WHEN PRINTING HTML
 * text is the text inside valid tags. Contains invalid tags encoded                                                        SHOULD BE USED TO PRINT EXCERPTS
 * val  is the html source cleaned from unaccepted tags. It is not encoded:                                                 SHOULD BE USED IN SAVE ACTIONS
 * isValid is true when every tag is accepted without forcing encoding
 * invalidTags is the list of encoded-killed tags
 */
class SanitizeResult {

    private final StringBuilder html = new StringBuilder();
    private final StringBuilder text = new StringBuilder();
    private final StringBuilder val = new StringBuilder();
    private boolean valid = true;
    private final List<String> invalidTags = new ArrayList<>();

    String getHtml() {
        return html.toString();
    }

    String getText() {
        return text.toString();
    }

    String getVal() {
        return val.toString();
    }

    boolean isValid() {
        return valid;
    }

    List<String> getInvalidTags() {
        return Collections.unmodifiableList(invalidTags);
    }

    boolean hasInvalidTags() {
        return !invalidTags.isEmpty();
    }

    void appendHtml(String fragment) {
        html.append(fragment);
    }

    void appendText(String fragment) {
        text.append(fragment);
    }

    void appendVal(String fragment) {
        val.append(fragment);
    }

    void addInvalidTag(String tag) {
        invalidTags.add(tag);
    }

    void setValid(boolean valid) {
        this.valid = valid;
    }
}