const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const removals = new Set();
const hosts = new Map();
const frames = [];
function container() {
    return { appendChild(child) { child.parent = this; } };
}
const body = container();
const form = container();
function remove(element) {
    const node = {
        contains(child) {
            for (let current = child; current; current = current.parent) {
                if (current === element) return true;
            }
            return false;
        }
    };
    for (const handler of [...removals]) handler(null, node);
    element.parent = null;
}
const context = { window: {}, requestAnimationFrame: callback => frames.push(callback),
    Wicket: { DOM: { remove }, Event: {
        Topic: { DOM_NODE_REMOVING: 'removing' },
        subscribe(topic, handler) { assert.equal(topic, 'removing'); removals.add(handler); },
        unsubscribe(topic, handler) { removals.delete(handler); }
    } },
    document: { body, getElementById: id => hosts.get(id), addEventListener() {} }
};
vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/java/org/brixcms/web/BrixModalDialog.js'), 'utf8'), context);

const scroller = { scrollTop: 0, getBoundingClientRect: () => ({ top: 100 }) };
const selected = { closest: () => scroller, getBoundingClientRect: () => ({ top: 700 }) };
const overlay = { querySelector: () => selected };
const host = { querySelector: () => overlay.parent === host ? overlay : null, closest: () => form };
overlay.parent = host;
hosts.set('picker', host);

context.window.BrixModalDialog.mount('picker');
assert.equal(overlay.parent, form, 'dialog must leave the selected grid row but remain in its form');
frames.shift()();
assert.equal(scroller.scrollTop, 600, 'the current selection must be brought into view');
context.window.BrixModalDialog.mount('picker');
assert.equal(frames.length, 0, 'an already mounted overlay must not be mounted again');
remove({});
assert.equal(overlay.parent, form, 'unrelated updates must leave the dialog open');
remove(host);
assert.equal(overlay.parent, null, 'replacing the original component must remove the relocated overlay');
assert.equal(removals.size, 0);

const plainOverlay = { querySelector: () => null };
const plainHost = { querySelector: () => plainOverlay, closest: () => null };
hosts.set('plain', plainHost);
context.window.BrixModalDialog.mount('plain');
assert.equal(plainOverlay.parent, body, 'dialogs without an enclosing form use the document body');
frames.shift()();
plainHost.parent = container();
remove(plainHost.parent);
assert.equal(plainOverlay.parent, null);
assert.equal(removals.size, 0);
console.log('Modal dialog mounting checks passed');
