#!/usr/bin/env node
/**
 * Merges the ads parameters from remote_config_template.json into a Remote Config template
 * downloaded from Firebase, so publishing the result does NOT remove your existing parameters.
 *
 * Usage:
 *   node firebase/merge_remote_config.js <downloaded-current-config.json> [output.json]
 *
 * - Existing parameters, groups, conditions and other settings are kept as they are.
 * - Ads parameters that already exist (top level or in any group) keep their current values;
 *   only missing ones are added, so real ad unit IDs are never overwritten by test IDs.
 *   Pass --overwrite to replace existing values with the template values.
 */
const fs = require('fs');
const path = require('path');

const args = process.argv.slice(2);
const overwrite = args.includes('--overwrite');
const [currentPath, outputPath = 'remote_config_merged.json'] = args.filter(a => a !== '--overwrite');

if (!currentPath) {
  console.error('Usage: node firebase/merge_remote_config.js <downloaded-current-config.json> [output.json] [--overwrite]');
  process.exit(1);
}

const template = JSON.parse(fs.readFileSync(path.join(__dirname, 'remote_config_template.json'), 'utf8'));
const current = JSON.parse(fs.readFileSync(currentPath, 'utf8'));
current.parameters = current.parameters || {};
current.parameterGroups = current.parameterGroups || {};

let added = 0, kept = 0, replaced = 0;

for (const [groupName, group] of Object.entries(template.parameterGroups)) {
  for (const [key, param] of Object.entries(group.parameters)) {
    // A key may live either at the top level or in exactly one group; find where it is today.
    let existing = null;
    if (current.parameters[key]) {
      existing = current.parameters[key];
      delete current.parameters[key];
    }
    for (const g of Object.values(current.parameterGroups)) {
      if (g.parameters && g.parameters[key]) {
        existing = g.parameters[key];
        delete g.parameters[key];
      }
    }

    const target = current.parameterGroups[groupName] ||
      (current.parameterGroups[groupName] = { description: group.description, parameters: {} });
    target.parameters = target.parameters || {};

    if (existing && !overwrite) {
      target.parameters[key] = existing;
      kept++;
    } else {
      target.parameters[key] = param;
      existing ? replaced++ : added++;
    }
  }
}

// Drop groups left empty by moving keys into the ads group.
for (const [name, g] of Object.entries(current.parameterGroups)) {
  if (!g.parameters || Object.keys(g.parameters).length === 0) delete current.parameterGroups[name];
}

fs.writeFileSync(outputPath, JSON.stringify(current, null, 2) + '\n');
console.log(`Wrote ${outputPath}: ${added} added, ${kept} kept, ${replaced} replaced. Other parameters untouched.`);
