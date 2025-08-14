// 获取 “列表项目” 关键字
function getItemKey(text) {
    text = pre(text);

    if (text.length >= 20) {
        return "ge 20";
    }

    var key = "单击此处添加文本";
    if (text.indexOf(pre(key)) != -1) {
        return key;
    }

    key = "Supporting text here";
    if (text.indexOf(pre(key)) != -1) {
        return key;
    }

    return null;
}

// 获取 “列表项目” 字体大小
function getItemFontSize(text, oldFontSize) {
    oldFontSize = parseFloat(oldFontSize)
    if (oldFontSize < 10) {
        return "20px";
    }
    return null;
}

var nos = [
    '1', '2', '3', '4', '5', '6', '7', '8', '9',
    '01', '02', '03', '04', '05', '06', '07', '08', '09'
];

// 获取 “列表项标题” 关键字
function getItemTitleKey(text) {
    text = pre(text);

    for (var i = 0, length = nos.length; i < length; i++) {
        if (nos[i] === text) {
            return null;
        }
    }

    var key = "Text here";
    if (text === pre(key)) {
        return key;
    }

    key = "Text";
    if (text === pre(key)) {
        return key;
    }

    key = "… text";
    if (text === pre(key)) {
        return key;
    }

    key = "XXX";
    if (text === pre(key)) {
        return key;
    }

    if (text.length <= 7) {
        return "le 7";
    }

    key = "单击此处添加标题";
    if (text.indexOf(pre(key)) != -1) {
        return key;
    }

    return null;
}

// 获取 “列表项标题” 字体大小
function getItemTitleFontSize(text, oldFontSize) {
    return null;
}

function pre(str) {
    return str.replace(/\s+/g, '').toLowerCase();
}