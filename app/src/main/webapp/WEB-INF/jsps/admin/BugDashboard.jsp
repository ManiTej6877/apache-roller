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

<h2>Bug Dashboard</h2>

<s:if test="bugReports.isEmpty()">
    <p>No bug reports available.</p>
</s:if>
<s:else>
    <table class="table table-striped table-bordered">
        <thead>
        <tr>
            <th>Title</th>
            <th>Reporter</th>
            <th>Category</th>
            <th>Status</th>
            <th>Severity</th>
            <th>Created</th>
            <th>Update Status</th>
            <th>Delete</th>
        </tr>
        </thead>
        <tbody>
        <s:iterator value="bugReports" var="bug">
            <tr>
                <td><s:property value="#bug.title"/></td>
                <td><s:property value="#bug.reportedBy.userName"/></td>
                <td><s:property value="#bug.category"/></td>
                <td><s:property value="#bug.status"/></td>
                <td><s:property value="#bug.severity"/></td>
                <td><s:date name="#bug.dateCreated" format="yyyy-MM-dd HH:mm"/></td>
                <td>
                    <s:form action="bugDashboard!updateStatus" method="post" cssClass="form-inline">
                        <s:hidden name="salt"/>
                        <s:hidden name="id" value="%{#bug.id}"/>
                        <s:select name="status"
                                  cssClass="form-control input-sm"
                                  list="# {'OPEN':'OPEN','IN_PROGRESS':'IN_PROGRESS','RESOLVED':'RESOLVED','CLOSED':'CLOSED'}"
                                  value="%{#bug.status.toString()}"/>
                        <button type="submit" class="btn btn-xs btn-primary">Update</button>
                    </s:form>
                </td>
                <td>
                    <s:url action="bugDashboard!delete" var="deleteUrl">
                        <s:param name="id" value="#bug.id"/>
                    </s:url>
                    <a href="<s:property value='deleteUrl'/>" class="btn btn-xs btn-danger">Delete</a>
                </td>
            </tr>
        </s:iterator>
        </tbody>
    </table>
</s:else>
