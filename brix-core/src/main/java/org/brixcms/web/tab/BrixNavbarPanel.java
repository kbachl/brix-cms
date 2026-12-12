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

package org.brixcms.web.tab;

import java.util.List;

import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.OnEventHeaderItem;

@SuppressWarnings("serial")
public class BrixNavbarPanel extends BrixTabbedPanel {

    public BrixNavbarPanel(String id, List<IBrixTab> tabs) {
        super(id, sort(tabs));
    }

    @Override
    public void renderHead(IHeaderResponse response) {
        super.renderHead(response);
        response.render(OnEventHeaderItem.forMarkupId("brix-navbar-toggle", "click", """
                const menu = document.getElementById(this.getAttribute('aria-controls'));
                this.setAttribute('aria-expanded', menu.classList.toggle('show'));
                """));
    }

    @Override
    protected String getTabContainerCssClass() {
        return "navbar-nav";
    }

}
