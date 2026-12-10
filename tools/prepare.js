// Готовит проект к сборке APK.
//  node tools/prepare.js assets    — копирует шрифты и pdf.js в www/
//  node tools/prepare.js manifest  — добавляет разрешения Android
const fs = require('fs'), path = require('path');
const mode = process.argv[2];

function copy(from, to) {
  fs.mkdirSync(path.dirname(to), { recursive: true });
  fs.copyFileSync(from, to);
}

if (mode === 'assets') {
  for (const w of [400, 500, 600, 700])
    for (const sub of ['latin', 'cyrillic', 'hebrew']) {
      const f = `rubik-${sub}-${w}-normal.woff2`;
      copy(`node_modules/@fontsource/rubik/files/${f}`, `www/fonts/${f}`);
    }
  for (const f of ['pdf.min.js', 'pdf.worker.min.js'])
    copy(`node_modules/pdfjs-dist/build/${f}`, `www/vendor/${f}`);
  console.log('assets: шрифты и pdf.js скопированы в www/');
}

if (mode === 'manifest') {
  const p = 'android/app/src/main/AndroidManifest.xml';
  let x = fs.readFileSync(p, 'utf8');
  const perms = [
    'android.permission.READ_CONTACTS',
    'android.permission.CAMERA',
    'android.permission.READ_MEDIA_IMAGES',
    'android.permission.POST_NOTIFICATIONS',
    'android.permission.SCHEDULE_EXACT_ALARM',
  ];
  let add = '';
  for (const n of perms)
    if (!x.includes(`"${n}"`)) add += `    <uses-permission android:name="${n}" />\n`;
  if (!x.includes('android.permission.READ_EXTERNAL_STORAGE'))
    add += '    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />\n';
  if (!x.includes('android.hardware.camera'))
    add += '    <uses-feature android:name="android.hardware.camera" android:required="false" />\n';
  if (add) x = x.replace('</manifest>', add + '</manifest>');
  fs.writeFileSync(p, x);
  console.log('manifest: разрешения добавлены');
}
