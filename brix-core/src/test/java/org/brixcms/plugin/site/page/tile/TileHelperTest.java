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

package org.brixcms.plugin.site.page.tile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.util.Collection;

import org.apache.wicket.ThreadContext;
import org.apache.wicket.mock.MockWebRequest;
import org.apache.wicket.mock.MockWebResponse;
import org.apache.wicket.request.IRequestMapper;
import org.apache.wicket.request.Url;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.cycle.RequestCycleContext;
import org.brixcms.Brix;
import org.brixcms.auth.AuthorizationStrategy;
import org.brixcms.config.BrixConfig;
import org.brixcms.registry.ExtensionPoint;
import org.brixcms.registry.ExtensionPointRegistry;
import org.brixcms.web.tile.unknown.UnknownTile;
import org.easymock.EasyMock;
import org.junit.After;
import org.junit.Test;

public class TileHelperTest {
    @After
    public void detachThreadContext() {
        ThreadContext.detach();
    }

    @Test
    public void indexesTilesOncePerRequestAndPreservesFirstMatchAndFallback() {
        CountingRegistry registry = new CountingRegistry();
        Brix brix = brix(registry);
        Tile first = registerTile(brix, "first");
        registerTile(brix, "first");
        Tile second = registerTile(brix, "second");
        bindRequestCycle();

        assertSame(second, Tile.Helper.getTileOfType("second", brix));
        assertSame(first, Tile.Helper.getTileOfType("first", brix));
        assertSame(second, Tile.Helper.getTileOfType("second", brix));
        assertSame(UnknownTile.INSTANCE, Tile.Helper.getTileOfType("missing", brix));
        assertSame(UnknownTile.INSTANCE, Tile.Helper.getTileOfType(null, brix));
        assertEquals("Only one registry snapshot is needed per request", 1, registry.tileLookups);
    }

    @Test
    public void nextRequestSeesNewRegistrations() {
        CountingRegistry registry = new CountingRegistry();
        Brix brix = brix(registry);
        bindRequestCycle();
        assertSame(UnknownTile.INSTANCE, Tile.Helper.getTileOfType("added", brix));

        Tile added = registerTile(brix, "added");
        bindRequestCycle();

        assertSame(added, Tile.Helper.getTileOfType("added", brix));
        assertEquals(2, registry.tileLookups);
    }

    @Test
    public void differentBrixInstancesDoNotShareTileTypes() {
        Brix firstBrix = brix(new CountingRegistry());
        Brix secondBrix = brix(new CountingRegistry());
        Tile first = registerTile(firstBrix, "shared-name");
        Tile second = registerTile(secondBrix, "shared-name");
        bindRequestCycle();

        assertSame(first, Tile.Helper.getTileOfType("shared-name", firstBrix));
        assertSame(second, Tile.Helper.getTileOfType("shared-name", secondBrix));
        assertSame(first, Tile.Helper.getTileOfType("shared-name", firstBrix));
    }

    @Test
    public void looksUpCurrentRegistrationsWithoutARequest() {
        CountingRegistry registry = new CountingRegistry();
        Brix brix = brix(registry);
        assertSame(UnknownTile.INSTANCE, Tile.Helper.getTileOfType("added", brix));

        Tile added = registerTile(brix, "added");

        assertSame(added, Tile.Helper.getTileOfType("added", brix));
        assertSame(UnknownTile.INSTANCE, Tile.Helper.getTileOfType(null, brix));
        assertEquals(3, registry.tileLookups);
    }

    private static Tile registerTile(Brix brix, String type) {
        Tile tile = EasyMock.createMock(Tile.class);
        EasyMock.expect(tile.getTypeName()).andReturn(type).anyTimes();
        EasyMock.replay(tile);
        brix.getConfig().getRegistry().register(Tile.POINT, tile);
        return tile;
    }

    private static Brix brix(ExtensionPointRegistry registry) {
        return new Brix(new BrixConfig(null, null, null) {
            @Override
            public ExtensionPointRegistry getRegistry() {
                return registry;
            }
        }) {
            @Override
            public AuthorizationStrategy newAuthorizationStrategy() {
                return null;
            }
        };
    }

    private static void bindRequestCycle() {
        IRequestMapper mapper = EasyMock.createNiceMock(IRequestMapper.class);
        EasyMock.replay(mapper);
        ThreadContext.setRequestCycle(new RequestCycle(new RequestCycleContext(
                new MockWebRequest(Url.parse("")), new MockWebResponse(), mapper, exception -> null)));
    }

    private static class CountingRegistry extends ExtensionPointRegistry {
        private int tileLookups;

        @Override
        public <T> Collection<T> lookupCollection(ExtensionPoint<T> point) {
            if (point == Tile.POINT) {
                tileLookups++;
            }
            return super.lookupCollection(point);
        }
    }
}
