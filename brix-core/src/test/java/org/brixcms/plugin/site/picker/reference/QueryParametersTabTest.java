/**
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.brixcms.plugin.site.picker.reference;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.apache.wicket.util.tester.FormTester;
import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.web.nodepage.BrixPageParameters;
import org.junit.Test;

public class QueryParametersTabTest {
    @Test
    public void addingParametersPreservesMultipleValuesAndIndexedParameters() {
        WicketTester tester = new WicketTester();
        try {
            BrixPageParameters parameters = new BrixPageParameters();
            parameters.add("filter", "red");
            parameters.add("filter", "blue");
            parameters.set(0, "path");
            tester.startComponentInPage(new QueryParametersTab("parameters") {
                @Override
                protected BrixPageParameters getPageParameters() {
                    return parameters;
                }
            });

            addParameter(tester, "filter", "green");
            assertEquals(List.of("blue", "green", "red"), parameters.getValues("filter").stream()
                    .map(value -> value.toString()).toList());

            addParameter(tester, "sort", "ascending");
            assertEquals(List.of("blue", "green", "red"), parameters.getValues("filter").stream()
                    .map(value -> value.toString()).toList());
            assertEquals("ascending", parameters.get("sort").toString());
            assertEquals("path", parameters.get(0).toString());
        } finally {
            tester.destroy();
        }
    }

    private static void addParameter(WicketTester tester, String key, String value) {
        FormTester form = tester.newFormTester("parameters:newForm");
        form.setValue("key", key);
        form.setValue("value", value);
        tester.executeAjaxEvent("parameters:newForm:add", "click");
        tester.assertNoErrorMessage();
    }
}
