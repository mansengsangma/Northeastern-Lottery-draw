const http = require('http');
const fs = require('fs');
const path = require('path');
const url = require('url');

const PORT = process.env.PORT || 8080;
const APK_PATH = path.join(__dirname, '.build-outputs', 'app-debug.apk');

const server = http.createServer((req, res) => {
    const parsedUrl = url.parse(req.url, true);
    let pathname = parsedUrl.pathname;

    if (pathname === '/.well-known/assetlinks.json' || pathname === '/assetlinks.json') {
        const assetPath = path.join(__dirname, 'public', '.well-known', 'assetlinks.json');
        if (fs.existsSync(assetPath)) {
            res.writeHead(200, { 'Content-Type': 'application/json' });
            const readStream = fs.createReadStream(assetPath);
            readStream.pipe(res);
        } else {
            res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
            res.end('Assetlinks file not found');
        }
    } else if (pathname === '/download' || pathname === '/app-debug.apk' || pathname === '/NELottery.apk' || pathname === '/nelottery.apk') {
        // Serve the APK file
        if (fs.existsSync(APK_PATH)) {
            const stat = fs.statSync(APK_PATH);
            res.writeHead(200, {
                'Content-Type': 'application/vnd.android.package-archive',
                'Content-Length': stat.size,
                'Content-Disposition': 'attachment; filename="NELottery.apk"',
                'Cache-Control': 'no-cache'
            });
            const readStream = fs.createReadStream(APK_PATH);
            readStream.pipe(res);
        } else {
            res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
            res.end('APK file is compiling or not found. Please try again in a few moments!');
        }
    } else if (pathname === '/admin' || pathname === '/admin_panel.html') {
        const adminPath = path.join(__dirname, 'admin_panel.html');
        if (fs.existsSync(adminPath)) {
            res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
            const readStream = fs.createReadStream(adminPath);
            readStream.pipe(res);
        } else {
            res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
            res.end('Admin panel file not found.');
        }
    } else {
        // Extract referral code from query parameter 'ref' or path (e.g. /ref=CODE or /ref/CODE)
        let refCode = parsedUrl.query.ref || '';
        if (!refCode) {
            const pathMatch = req.url.match(/(?:\/ref[=/]|\?ref=|ref=)([a-zA-Z0-9_-]+)/);
            if (pathMatch) {
                refCode = pathMatch[1];
            }
        }
        if (refCode.includes(' ') && !refCode.includes('+')) {
            refCode = refCode.replace(/ /g, '+');
        }
        
        // Beautiful Material Design 3 inspired landing page
        const html = `<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>NE Lottery - Download App</title>
    <link href="https://fonts.googleapis.com/css2?family=Space+Grotesk:wght@400;500;700&display=swap" rel="stylesheet">
    <style>
        * {
            box-sizing: border-box;
            margin: 0;
            padding: 0;
        }
        body {
            font-family: 'Space Grotesk', sans-serif;
            background-color: #0d0d0d;
            color: #ffffff;
            display: flex;
            justify-content: center;
            align-items: center;
            min-height: 100vh;
            padding: 20px;
            overflow-x: hidden;
        }
        .container {
            max-width: 480px;
            width: 100%;
            text-align: center;
            background: linear-gradient(145deg, #151515, #1d1d1d);
            border: 1px solid #2d2d2d;
            border-radius: 24px;
            padding: 40px 24px;
            box-shadow: 0 10px 30px rgba(0, 0, 0, 0.5);
            position: relative;
        }
        .container::before {
            content: '';
            position: absolute;
            top: -2px;
            left: -2px;
            right: -2px;
            bottom: -2px;
            background: linear-gradient(45deg, #C2185B, #FFD700);
            border-radius: 26px;
            z-index: -1;
            opacity: 0.15;
        }
        .logo-badge {
            font-size: 56px;
            margin-bottom: 20px;
            display: inline-block;
            animation: float 3s ease-in-out infinite;
        }
        @keyframes float {
            0%, 100% { transform: translateY(0); }
            50% { transform: translateY(-8px); }
        }
        h1 {
            font-size: 32px;
            font-weight: 700;
            color: #FFD700;
            margin-bottom: 12px;
            letter-spacing: 0.5px;
        }
        .subtitle {
            font-size: 16px;
            color: #b0b0b0;
            margin-bottom: 30px;
            line-height: 1.5;
        }
        
        /* Referral Box */
        .referral-box {
            background-color: rgba(194, 24, 91, 0.1);
            border: 1px dashed #C2185B;
            border-radius: 16px;
            padding: 20px;
            margin-bottom: 32px;
        }
        .referral-label {
            font-size: 11px;
            font-weight: 700;
            color: #C2185B;
            text-transform: uppercase;
            letter-spacing: 2px;
            margin-bottom: 8px;
        }
        .referral-code {
            font-size: 28px;
            font-weight: 700;
            color: #ffffff;
            letter-spacing: 1.5px;
            margin-bottom: 12px;
        }
        .btn-copy {
            background-color: #C2185B;
            color: #ffffff;
            border: none;
            border-radius: 8px;
            padding: 8px 16px;
            font-size: 14px;
            font-weight: 500;
            cursor: pointer;
            transition: all 0.2s ease;
            display: inline-flex;
            align-items: center;
            gap: 6px;
        }
        .btn-copy:hover {
            background-color: #d81b60;
            transform: translateY(-1px);
        }
        .btn-copy:active {
            transform: translateY(1px);
        }

        /* Download Button */
        .btn-download {
            background: linear-gradient(90deg, #FFD700, #FFA000);
            color: #000000;
            border: none;
            border-radius: 16px;
            padding: 18px 32px;
            font-size: 18px;
            font-weight: 700;
            width: 100%;
            cursor: pointer;
            box-shadow: 0 4px 15px rgba(255, 215, 0, 0.3);
            transition: all 0.2s ease;
            text-decoration: none;
            display: block;
            margin-bottom: 24px;
        }
        .btn-download:hover {
            transform: translateY(-2px);
            box-shadow: 0 6px 20px rgba(255, 215, 0, 0.45);
        }
        .btn-download:active {
            transform: translateY(1px);
        }

        /* Instructions list */
        .instructions {
            text-align: left;
            background-color: rgba(255, 255, 255, 0.03);
            border-radius: 16px;
            padding: 20px;
            border: 1px solid #222;
        }
        .instructions-title {
            font-size: 14px;
            font-weight: 700;
            color: #FFD700;
            margin-bottom: 12px;
            text-transform: uppercase;
            letter-spacing: 1px;
        }
        .instructions-step {
            display: flex;
            align-items: flex-start;
            margin-bottom: 12px;
            font-size: 14px;
            color: #d0d0d0;
            line-height: 1.4;
        }
        .instructions-step:last-child {
            margin-bottom: 0;
        }
        .step-number {
            background-color: rgba(255, 215, 0, 0.15);
            color: #FFD700;
            width: 22px;
            height: 22px;
            border-radius: 50%;
            display: flex;
            align-items: center;
            justify-content: center;
            font-weight: 700;
            font-size: 12px;
            margin-right: 12px;
            flex-shrink: 0;
            margin-top: 1px;
        }
        
        .toast {
            position: fixed;
            bottom: 20px;
            left: 50%;
            transform: translateX(-50%) translateY(100px);
            background-color: #2e7d32;
            color: white;
            padding: 12px 24px;
            border-radius: 30px;
            font-size: 14px;
            font-weight: 500;
            box-shadow: 0 4px 12px rgba(0,0,0,0.35);
            transition: transform 0.3s cubic-bezier(0.175, 0.885, 0.32, 1.275);
            z-index: 100;
        }
        .toast.show {
            transform: translateX(-50%) translateY(0);
        }
    </style>
</head>
<body>
    <div class="container">
        <div class="logo-badge">🎰</div>
        <h1>NE Lottery</h1>
        <p class="subtitle">Play exciting lotteries, check historic draw results, and manage your tickets securely on your Android phone!</p>
        
        ${refCode ? `
        <div class="referral-box">
            <p class="referral-label">Your Friend's Referral Code</p>
            <p class="referral-code" id="refCodeText">${refCode}</p>
            <button class="btn-copy" onclick="copyReferralCode()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"></rect><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path></svg>
                Copy Code
            </button>
        </div>
        ` : ''}
        
        <a href="/download" class="btn-download">Download App (APK)</a>
        
        <div class="instructions">
            <p class="instructions-title">How to Install & Play</p>
            <div class="instructions-step">
                <div class="step-number">1</div>
                <div>Click the <b>Download App</b> button above to save the <b>NELottery.apk</b> file.</div>
            </div>
            <div class="instructions-step">
                <div class="step-number">2</div>
                <div>Open the downloaded APK and tap <b>Install</b> (allow installation from unknown sources if prompted).</div>
            </div>
            ${refCode ? `
            <div class="instructions-step">
                <div class="step-number">3</div>
                <div>Open the app, go to Register, and enter the referral code: <b>${refCode}</b>.</div>
            </div>
            ` : `
            <div class="instructions-step">
                <div class="step-number">3</div>
                <div>Open the app, sign up, and start playing!</div>
            </div>
            `}
        </div>
    </div>

    <div class="toast" id="toast">Referral Code Copied!</div>

    <script>
        function copyReferralCode() {
            const code = document.getElementById('refCodeText').innerText;
            navigator.clipboard.writeText(code).then(() => {
                const toast = document.getElementById('toast');
                toast.classList.add('show');
                setTimeout(() => {
                    toast.classList.remove('show');
                }, 2500);
            });
        }
    </script>
</body>
</html>`;
        res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
        res.end(html);
    } else {
        res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
        res.end('Page not found');
    }
});

server.listen(PORT, '0.0.0.0', () => {
    console.log(`Server is listening on port ${PORT}`);
});
