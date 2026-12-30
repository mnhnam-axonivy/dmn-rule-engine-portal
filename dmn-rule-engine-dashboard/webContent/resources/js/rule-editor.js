/*
 * The DMN editor of Apache KIE in the dialog RuleEditor. The DMN goes in and out through the hidden field
 * .rule-editor-dmn.
 */
var RuleEditor = (function () {
  'use strict';

  var READY_FALLBACK_MS = 15000;
  var state = { editor: null, ready: false, dirty: false, busy: false, fallback: null };

  function part(name) {
    return document.querySelector('.' + name);
  }

  function setting(name) {
    return part('rule-editor').getAttribute('data-' + name) || '';
  }

  function open() {
    var container = part('rule-editor-container');
    if (!container) {
      part('rule-editor-loading').hidden = true; // nothing to show: the dialog says why
      return;
    }
    if (!window.DmnEditor) {
      problem(setting('text-not-loaded'));
      return;
    }
    // in case the editor frame never reports ready
    state.fallback = setTimeout(markReady, READY_FALLBACK_MS);
    state.editor = window.DmnEditor.open({
      container: container,
      initialContent: Promise.resolve(part('rule-editor-dmn').value),
      initialFileNormalizedPosixPathRelativeToTheWorkspaceRoot: setting('model') + '.dmn',
      readOnly: setting('read-only') === 'true',
      onError: function () {
        problem(setting('text-cannot-open'));
      }
    });
    state.editor.subscribeToContentChanges(function (dirty) {
      state.dirty = dirty;
      render();
    });
    render();
  }

  function markReady() {
    clearTimeout(state.fallback);
    state.ready = true;
    render();
  }

  function check() {
    withContent(window.ruleEditorCheck);
  }

  function save(activate) {
    withContent(function () {
      window.ruleEditorSave([{ name: 'activate', value: activate }]);
    });
  }

  function withContent(send) {
    if (!state.ready || state.busy) {
      return;
    }
    state.busy = true;
    render();
    state.editor.getContent().then(function (xml) {
      part('rule-editor-dmn').value = xml;
      send();
    }).catch(function () {
      state.busy = false;
      render();
    });
  }

  /** oncomplete of check and save */
  function done() {
    state.busy = false;
    if (document.querySelector('[id$=":notices"]').getAttribute('data-saved') === 'true') {
      state.editor.markAsSaved();
      state.dirty = false;
    }
    render();
  }

  function close() {
    if (state.dirty && !window.confirm(setting('text-leave'))) {
      return;
    }
    state.dirty = false;
    window.ruleEditorClose();
  }

  function render() {
    part('rule-editor-dirty').hidden = !state.dirty;
    var loading = part('rule-editor-loading');
    if (!loading.classList.contains('text-red-600')) {
      loading.hidden = state.ready;
    }
    document.querySelectorAll('.rule-editor-action').forEach(function (button) {
      var disabled = !state.ready || state.busy;
      button.disabled = disabled;
      button.classList.toggle('ui-state-disabled', disabled);
    });
  }

  function problem(message) {
    clearTimeout(state.fallback);
    var loading = part('rule-editor-loading');
    loading.textContent = message;
    loading.classList.replace('text-color-secondary', 'text-red-600');
    loading.hidden = false;
    render();
  }

  window.addEventListener('message', function (event) {
    var frame = document.querySelector('.rule-editor-container iframe');
    if (frame && event.source === frame.contentWindow && event.data && event.data.type === 'kogitoEditor_ready') {
      markReady();
    }
  });

  window.addEventListener('beforeunload', function (event) {
    if (state.dirty) {
      event.preventDefault();
      event.returnValue = '';
    }
  });

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', open);
  } else {
    open();
  }

  return { check: check, save: save, done: done, close: close };
})();
