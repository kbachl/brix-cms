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

package org.brixcms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.brixcms.auth.AuthorizationStrategy;
import org.brixcms.config.BrixConfig;
import org.brixcms.registry.ExtensionPointRegistry;
import org.easymock.EasyMock;
import org.junit.Before;
import org.junit.Test;

public class BrixPluginCacheTest {
    private Brix brix;
    private ExtensionPointRegistry registry;

    @Before
    public void setUp() {
        brix = new Brix(new BrixConfig(null, null, null)) {
            @Override
            public AuthorizationStrategy newAuthorizationStrategy() {
                return null;
            }
        };
        registry = brix.getConfig().getRegistry();
    }

    @Test
    public void preservesOrderFirstMatchAndLookupValidation() {
        Plugin first = registerPlugin(() -> "product");
        registerPlugin(() -> "product");

        Collection<Plugin> plugins = brix.getPlugins();
        assertEquals(new ArrayList<>(registry.lookupCollection(Plugin.POINT)), new ArrayList<>(plugins));
        assertSame(plugins, brix.getPlugins());
        assertSame(first, brix.getPlugin("product"));
        assertNull(brix.getPlugin("unknown"));
        assertThrows(IllegalArgumentException.class, () -> brix.getPlugin(null));
        assertThrows(UnsupportedOperationException.class, plugins::clear);
    }

    @Test
    public void concurrentLookupWaitsForTheCompleteIdMap() throws Exception {
        CountDownLatch buildingMap = new CountDownLatch(1);
        CountDownLatch continueBuilding = new CountDownLatch(1);
        Plugin plugin = registerPlugin(() -> {
            buildingMap.countDown();
            await(continueBuilding);
            return "product";
        });
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Collection<Plugin>> builder = executor.submit(brix::getPlugins);
            await(buildingMap);
            CountDownLatch lookupStarted = new CountDownLatch(1);
            Future<Plugin> reader = executor.submit(() -> {
                lookupStarted.countDown();
                return brix.getPlugin("product");
            });
            await(lookupStarted);

            // Keep getId() paused so a reader cannot use a partially built cache.
            assertThrows(TimeoutException.class, () -> reader.get(100, TimeUnit.MILLISECONDS));
            continueBuilding.countDown();
            assertSame(plugin, reader.get(5, TimeUnit.SECONDS));
            assertSame(builder.get(5, TimeUnit.SECONDS), brix.getPlugins());
        } finally {
            continueBuilding.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    public void failedBuildDoesNotPublishAPartialCache() {
        AtomicInteger attempts = new AtomicInteger();
        Plugin plugin = registerPlugin(() -> {
            if (attempts.getAndIncrement() == 0) {
                throw new IllegalStateException("id lookup failed");
            }
            return "product";
        });

        assertThrows(IllegalStateException.class, brix::getPlugins);
        assertSame(plugin, brix.getPlugin("product"));
        assertTrue(brix.getPlugins().contains(plugin));
        assertEquals(2, attempts.get());
    }

    private Plugin registerPlugin(Supplier<String> id) {
        Plugin plugin = EasyMock.createMock(Plugin.class);
        EasyMock.expect(plugin.getId()).andAnswer(id::get).anyTimes();
        EasyMock.replay(plugin);
        registry.register(Plugin.POINT, plugin);
        return plugin;
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue("Timed out waiting for the test thread", latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
