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

<h2>Report a Bug</h2>

<s:form action="bugReports!save" method="post" theme="bootstrap" cssClass="form-vertical">
    <s:hidden name="salt"/>

    <s:textfield name="title" label="Title" cssClass="form-control" required="true"/>
    <s:textarea name="description" label="Description" cssClass="form-control" rows="5" required="true"/>

    <s:select name="category"
              label="Category"
              cssClass="form-control"
              list="# {'BROKEN_LINK':'Broken Link','BROKEN_BUTTON':'Broken Button','UI_GLITCH':'UI Glitch','AUTH_ISSUE':'Auth Issue','PERFORMANCE':'Performance','OTHER':'Other'}"
              value="'OTHER'"/>

    <s:select name="severity"
              label="Severity"
              cssClass="form-control"
              list="# {'LOW':'Low','MEDIUM':'Medium','HIGH':'High','CRITICAL':'Critical'}"
              value="'MEDIUM'"/>

    <s:textfield name="pageUrl" label="Page URL" cssClass="form-control"/>
    <s:textfield name="tagsCsv" label="Tags (comma separated)" cssClass="form-control"/>

    <button type="submit" class="btn btn-primary">Submit Bug</button>
</s:form>

<hr/>

<h3>Your Reported Bugs</h3>

<s:if test="bugReports.isEmpty()">
    <p>No bugs reported yet.</p>
</s:if>
<s:else>
    <table class="table table-striped table-bordered">
        <thead>
        <tr>
            <th>Title</th>
            <th>Category</th>
            <th>Status</th>
            <th>Severity</th>
            <th>Created</th>
            <th>Actions</th>
        </tr>
        </thead>
        <tbody>
        <s:iterator value="bugReports" var="bug">
            <tr>
                <td><s:property value="#bug.title"/></td>
                <td><s:property value="#bug.category"/></td>
                <td><s:property value="#bug.status"/></td>
                <td><s:property value="#bug.severity"/></td>
                <td><s:date name="#bug.dateCreated" format="yyyy-MM-dd HH:mm"/></td>
                <td>
                    <s:url action="bugReports!delete" var="deleteUrl">
                        <s:param name="id" value="#bug.id"/>
                    </s:url>
                    <a href="<s:property value='deleteUrl'/>" class="btn btn-xs btn-danger">Delete</a>
                </td>
            </tr>
        </s:iterator>
        </tbody>
    </table>
</s:else>
