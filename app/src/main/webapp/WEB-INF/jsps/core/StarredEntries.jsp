<%--
  Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  The ASF licenses this file to You
  under the Apache License, Version 2.0 (the "License"); you may not
  use this file except in compliance with the License.
  You may obtain a copy of the License at

      http://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.  For additional information regarding
  copyright in this work, please see the NOTICE file in the top level
  directory of this distribution.
--%>
<%@ include file="/WEB-INF/jsps/taglibs-struts2.jsp" %>

<h2>My Starred Blogposts</h2>

<s:if test="items.isEmpty()">
    <p>You have not starred any blogposts yet.</p>
</s:if>
<s:else>
    <ul class="list-unstyled">
        <s:iterator var="star" value="items">
            <li style="margin-bottom: 12px;">
                <a href="<s:property value="#star.weblogEntry.permaLink"/>">
                    <strong><s:property value="#star.weblogEntry.title"/></strong>
                </a>
                <br/>
                <span>Weblog: <s:property value="#star.weblogEntry.website.name"/></span>
                <br/>
                <span>Starred on: <s:date name="#star.starTime" format="yyyy-MM-dd HH:mm:ss"/></span>
            </li>
        </s:iterator>
    </ul>

    <div>
        <s:if test="prevLink != null">
            <a href="<s:property value="prevLink"/>">&larr; Newer</a>
        </s:if>
        <s:if test="prevLink != null && nextLink != null"> | </s:if>
        <s:if test="nextLink != null">
            <a href="<s:property value="nextLink"/>">Older &rarr;</a>
        </s:if>
    </div>
</s:else>
