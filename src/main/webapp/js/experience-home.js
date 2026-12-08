/*
 *    Copyright 2010-2026 the original author or authors.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
(() => {
    const picker = document.querySelector('#experience-picker');
    const choices = picker.querySelector('.picker-choices');
    const pet = picker.querySelector('.picker-pet');
    const select = picker.querySelector('#picker-item');
    const single = picker.querySelector('.picker-single');
    const groups = Array.from(select.querySelectorAll('optgroup'));
    const names = {
        'K9-BD-01': '불도그', 'K9-PO-02': '푸들', 'K9-DL-01': '달마시안',
        'K9-CW-01': '치와와', 'K9-RT-01': '골든 리트리버', 'K9-RT-02': '래브라도 리트리버',
        'FL-DSH-01': '맨스', 'FL-DLH-02': '페르시안',
        'FI-SW-01': '엔젤피시', 'FI-SW-02': '타이거샤크', 'FI-FW-01': '비단잉어', 'FI-FW-02': '금붕어',
        'AV-CB-01': '아마존앵무', 'AV-SB-02': '핀치', 'RP-SN-01': '방울뱀', 'RP-LI-02': '이구아나'
    };
    const traits = {
        'Male Adult': '성체 수컷', 'Adult Male': '성체 수컷', 'Adult Female': '성체 암컷',
        'Male Puppy': '새끼 수컷', 'Female Puppy': '새끼 암컷',
        'Spotless Male Puppy': '반점 없는 새끼 수컷', 'Spotted Adult Female': '반점 있는 성체 암컷',
        Large: '큰 크기', Small: '작은 크기', Spotted: '반점 있음', Spotless: '반점 없음',
        Tailless: '꼬리 없음', 'With tail': '꼬리 있음', Venomless: '독 없음', Rattleless: '방울 없음'
    };

    // The native select is also the complete fallback if scripts are unavailable.
    function choose(group) {
        for (const other of groups) {
            other.hidden = other.disabled = other !== group;
        }
        if (select.selectedOptions[0]?.parentElement !== group) {
            select.value = group.firstElementChild.value;
        }
        const onlyItem = group.childElementCount === 1;
        select.hidden = select.labels[0].hidden = onlyItem;
        single.hidden = !onlyItem;
        if (onlyItem) {
            single.querySelector('output').value = (names[group.dataset.product] || group.label) + ' · ' + select.value;
        }
        pet.src = group.dataset.sprite;
        pet.hidden = false;
    }

    const radios = new Map();
    for (const group of groups) {
        for (const option of group.children) {
            const trait = option.text.split(' · ')[0];
            if (Object.hasOwn(traits, trait)) option.text = traits[trait] + ' · ' + option.value;
        }
        const card = document.createElement('label');
        const radio = document.createElement('input');
        radio.type = 'radio';
        radio.name = 'animal';
        radio.value = group.dataset.product;
        radios.set(group, radio);
        radio.addEventListener('change', () => choose(group));
        const title = document.createElement('span');
        title.textContent = names[radio.value] || group.label;
        card.append(radio, title);
        choices.append(card);
    }
    // Keep all options in the DOM so Back can restore the selected item by value.
    function syncFromItem() {
        const current = select.selectedOptions[0]?.parentElement || groups[0];
        radios.get(current).checked = true;
        choose(current);
    }

    syncFromItem();
    window.addEventListener('pageshow', syncFromItem);
    choices.hidden = false;
})();
