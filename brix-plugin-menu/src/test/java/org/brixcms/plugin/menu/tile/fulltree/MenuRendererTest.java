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

package org.brixcms.plugin.menu.tile.fulltree;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import javax.jcr.Node;

import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.jcr.api.JcrNode;
import org.brixcms.jcr.api.JcrNodeIterator;
import org.brixcms.jcr.api.JcrProperty;
import org.brixcms.jcr.api.JcrSession;
import org.brixcms.jcr.wrapper.BrixNode;
import org.brixcms.plugin.menu.Menu;
import org.brixcms.plugin.menu.Menu.ChildEntry;
import org.easymock.EasyMock;
import org.junit.Test;

public class MenuRendererTest {
    @Test
    public void rendersEmptyMenuWithItsCssClass() {
        WicketTester tester = new WicketTester();
        try {
            BrixNode tile = tile(node(Map.of()));
            tester.startComponentInPage(new MenuRenderer("menu", () -> tile));

            tester.assertContains("<ul class=\"navigation\"></ul>");
        } finally {
            tester.destroy();
        }
    }

    @Test
    public void computesSelectionOncePerRenderAndPreservesSelectedAncestors() {
        WicketTester tester = new WicketTester();
        try {
            BrixNode child = entry("Child");
            BrixNode tile = tile(node(Map.of(), entry("Parent", child), entry("Other")));
            int[] selectionPasses = { 0 };
            String[] selectedTitle = { "Child" };
            MenuRenderer renderer = new MenuRenderer("menu", () -> tile) {
                @Override
                protected Set<ChildEntry> getSelectedItems(Menu menu) {
                    selectionPasses[0]++;
                    return super.getSelectedItems(menu);
                }

                @Override
                protected boolean isSelected(ChildEntry entry) {
                    return selectedTitle[0].equals(entry.getTitle());
                }
            };

            tester.startComponentInPage(renderer);

            tester.assertContains("<li class=\"selected first\">Parent<ul>"
                    + "<li class=\"selected first last\">Child</li></ul></li>"
                    + "<li class=\"last\">Other</li>");
            assertEquals("Selection must traverse the menu only once", 1, selectionPasses[0]);

            selectedTitle[0] = "Other";
            tester.startComponentInPage(renderer);

            tester.assertContains("<li class=\"first\">Parent<ul>"
                    + "<li class=\"first last\">Child</li></ul></li>"
                    + "<li class=\"selected last\">Other</li>");
            assertEquals("Selection must be recomputed for the next render", 2, selectionPasses[0]);
        } finally {
            tester.destroy();
        }
    }

    private static BrixNode tile(BrixNode menu) {
        JcrProperty menuProperty = EasyMock.createMock(JcrProperty.class);
        EasyMock.expect(menuProperty.getNode()).andReturn(menu).anyTimes();
        EasyMock.replay(menuProperty);
        return node(Map.of("menu", menuProperty,
                "outerUlCssClass", property("navigation"),
                "selectedLiCssClass", property("selected"),
                "selectAllParentLi", property("true"),
                "firstLiCssClass", property("first"),
                "lastLiCssClass", property("last")));
    }

    private static BrixNode entry(String title, BrixNode... children) {
        return node(Map.of("title", property(title), "labelOrCode", property(title),
                "menuType", property("LABEL")), children);
    }

    private static JcrProperty property(String value) {
        JcrProperty property = EasyMock.createMock(JcrProperty.class);
        EasyMock.expect(property.getString()).andReturn(value).anyTimes();
        EasyMock.replay(property);
        return property;
    }

    private static BrixNode node(Map<String, JcrProperty> properties, BrixNode... children) {
        return new BrixNode(EasyMock.createNiceMock(Node.class), EasyMock.createNiceMock(JcrSession.class)) {
            @Override
            public boolean hasProperty(String name) {
                return properties.containsKey(name);
            }

            @Override
            public JcrProperty getProperty(String name) {
                return properties.get(name);
            }

            @Override
            public boolean hasNode(String name) {
                return "menu".equals(name);
            }

            @Override
            public JcrNode getNode(String name) {
                return this;
            }

            @Override
            public JcrNodeIterator getNodes(String namePattern) {
                Iterator<BrixNode> iterator = Arrays.asList(children).iterator();
                JcrNodeIterator result = EasyMock.createMock(JcrNodeIterator.class);
                EasyMock.expect(result.hasNext()).andAnswer(iterator::hasNext).anyTimes();
                EasyMock.expect(result.nextNode()).andAnswer(iterator::next).anyTimes();
                EasyMock.replay(result);
                return result;
            }
        };
    }
}
