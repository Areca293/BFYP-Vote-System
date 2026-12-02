'use strict';

async function voteRequest(path, method = 'GET', body) {
    const form = body instanceof FormData;
    const response = await fetch(path, {
        method,
        headers: body === undefined || form ? {} : { 'Content-Type': 'application/json' },
        body: body === undefined || form ? body : JSON.stringify(body)
    });
    if (!response.ok) throw new Error('服务暂时不可用，请重试');
    const result = await response.json();
    if (result.code !== '0') throw new Error(result.msg);
    return result.data;
}

function assetUrl(asset) {
    return '/api/vote-media/' + encodeURIComponent(asset.id);
}
