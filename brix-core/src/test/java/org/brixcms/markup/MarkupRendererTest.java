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

package org.brixcms.markup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;
import java.util.Map;

import org.apache.wicket.markup.Markup;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.markup.tag.ComponentTag;
import org.brixcms.markup.tag.Tag;
import org.brixcms.markup.tag.simple.SimpleTag;
import org.brixcms.markup.tag.simple.SimpleText;
import org.brixcms.plugin.site.page.tile.TileTag;
import org.easymock.EasyMock;
import org.junit.Test;

public class MarkupRendererTest {
    @Test
    public void letsWicketGenerateIdsOnlyForIncompatibleTileNames() {
        WicketTester tester = new WicketTester();
        try {
            for (String name : List.of("Uhr_ä.1-2", "clock+1", "time@home", "zeit 1")) {
                TileTag tile = new TileTag("div", Tag.Type.OPEN, Map.of("id", name), null, name);
                String componentId = MarkupHelper.getComponentID(tile);
                MarkupRenderer renderer = new MarkupRenderer(List.of(tile, new SimpleTag("div", Tag.Type.CLOSE, null)), null) {
                    @Override
                    void postprocessTagAttributes(Tag tag, Map<String, String> attributes) {
                        attributes.put("wicket:id", componentId);
                    }
                };
                Label label = new Label(componentId, name);
                label.setOutputMarkupId(true);
                tester.startComponentInPage(label, Markup.of("<html><body>" + renderer.render() + "</body></html>"));

                String htmlId = tester.getTagByWicketId(componentId).getAttribute("id");
                if ("Uhr_ä.1-2".equals(name)) {
                    assertEquals(name, htmlId);
                } else {
                    assertNotEquals(name, htmlId);
                    assertEquals(label.getMarkupId(), htmlId);
                }
                assertEquals(name, tile.getTileName());
                assertEquals(name, tile.getAttributeMap().get("id"));
            }
        } finally {
            tester.destroy();
        }
    }

    @Test
    public void rendersOrdinaryTagsWithoutPostprocessing() {
        MarkupRenderer renderer = new MarkupRenderer(List.of(
                new SimpleTag("div", Tag.Type.OPEN, Map.of("class", "content")),
                new SimpleText("Hello"),
                new SimpleTag("br", Tag.Type.OPEN_CLOSE, Map.of("id", "part+1")),
                new SimpleTag("div", Tag.Type.CLOSE, Map.of())), "<!DOCTYPE html>") {
            @Override
            void postprocessTagAttributes(Tag tag, Map<String, String> attributes) {
                fail("Ordinary tags do not need attribute postprocessing");
            }
        };

        assertEquals("<!DOCTYPE html><div class=\"content\">Hello<br id=\"part+1\" /></div>", renderer.render());
    }

    @Test
    public void readsDynamicAttributesAgainOnEveryRender() {
        String[] url = { "/first" };
        Tag tag = new SimpleTag("a", Tag.Type.OPEN, Map.of()) {
            @Override
            public Map<String, String> getAttributeMap() {
                return Map.of("href", url[0]);
            }
        };
        MarkupRenderer renderer = new MarkupRenderer(List.of(tag), null) {
            @Override
            void postprocessTagAttributes(Tag tag, Map<String, String> attributes) {
                fail("Dynamic attributes alone do not require postprocessing");
            }
        };

        assertEquals("<a href=\"/first\">", renderer.render());
        url[0] = "/second";
        assertEquals("<a href=\"/second\">", renderer.render());
    }

    @Test
    public void componentPostprocessingDoesNotModifySharedAttributes() {
        Map<String, String> original = Map.of("class", "tile");
        ComponentTag tag = EasyMock.createMock(ComponentTag.class);
        EasyMock.expect(tag.getName()).andReturn("span").anyTimes();
        EasyMock.expect(tag.getType()).andReturn(Tag.Type.OPEN_CLOSE).anyTimes();
        EasyMock.expect(tag.getAttributeMap()).andReturn(original).times(2);
        EasyMock.replay(tag);
        int[] renderCount = { 0 };
        MarkupRenderer renderer = new MarkupRenderer(List.of(tag), null) {
            @Override
            void postprocessTagAttributes(Tag tag, Map<String, String> attributes) {
                assertNotSame(original, attributes);
                assertEquals(original, attributes);
                attributes.put("wicket:id", "brix-" + ++renderCount[0]);
            }
        };

        String first = renderer.render();
        String second = renderer.render();

        assertTrue(first.contains("class=\"tile\""));
        assertTrue(first.contains("wicket:id=\"brix-1\""));
        assertTrue(second.contains("class=\"tile\""));
        assertTrue(second.contains("wicket:id=\"brix-2\""));
        assertEquals(Map.of("class", "tile"), original);
        EasyMock.verify(tag);
    }
}
