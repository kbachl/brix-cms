const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const InMethod = {};
vm.runInNewContext(fs.readFileSync(path.join(__dirname, '../../main/java/org/brixcms/web/admin/res/grid-edit-keys.js'), 'utf8'),
    { InMethod });

const clicks = [];
const field = {
    closest(selector) {
        assert.equal(selector, 'tr.imxt-grid-row');
        return { querySelector: action => ({ click: () => clicks.push(action) }) };
    }
};
assert.equal(InMethod.editKeyUp(field, { key: 'Enter' }), false);
assert.equal(InMethod.editKeyUp(field, { key: 'Escape' }), false);
assert.equal(InMethod.editKeyUp(field, { key: 'Tab' }), true);
assert.deepEqual(clicks, ['a.imxt-edit-submit', 'a.imxt-edit-cancel']);
console.log('Grid edit key checks passed');
