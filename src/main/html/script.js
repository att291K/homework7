
const buttonAdd = document.getElementById("add");
const buttonDel = document.getElementById("del");
const buttonUpdate = document.getElementById("upd");
const buttonList = document.getElementById("list");

const outputfild = document.getElementById("output");
const filds = document.querySelectorAll('input[type="text"]');
const random = () => Math.floor(Math.random() * 256);



buttonAdd.addEventListener("click", () => {
    if (!checkValue()) return;
    sendRequest("add");
    changeColor();
})
buttonDel.addEventListener("click", () => {
    if (!checkValue()) return;
    sendRequest("del");
    changeColor();
})
buttonUpdate.addEventListener("click", () => {
    if (!checkValue()) return;
    sendRequest("update");
    changeColor();
})
buttonList.addEventListener("click", () => {
    sendRequestGet("list");
    changeColor();
})

function checkValue(){
    for (let i = 0;i<filds.length; i++){
        if (filds[i].value.trim() === "") {
            alert("Текст не может быть пустым!");
            return false;
        }
    }
    return true;
}

function sendRequestGet(operation){
    const xhr = new XMLHttpRequest();

// обработчик получения ответа сервера
    xhr.onload = () => {
        if (xhr.status === 200) {
            outputfild.value = xhr.responseText;
            outputfild.innerText = xhr.responseText;
        } else {
            console.log("Server response: ", xhr.statusText);
        }
    };

// POST-запрос к ресурсу /user
    xhr.open("GET", "/"+operation);
    xhr.send();     // отправляем значение user в методе send
}


function sendRequest(operation){
    const xhr = new XMLHttpRequest();

    const valueFromSite ={
        id: 0,
        name: filds[0].value,
        city: filds[1].value,
        age: parseInt(filds[2].value)
    }

// обработчик получения ответа сервера
    xhr.onload = () => {
        if (xhr.status === 200) {
            console.log(xhr.responseText);
        } else {
            console.log("Server response: ", xhr.statusText);
        }
    };

// POST-запрос к ресурсу /user
    xhr.open("POST", "/"+operation);
    xhr.responseType = "json";
    xhr.setRequestHeader("Accept", "application/json");

    xhr.send(JSON.stringify(valueFromSite));     // отправляем значение user в методе send
}

function changeColor() {
    let buttons = [buttonAdd,buttonDel,buttonUpdate,buttonList];
    const random2 = () => Math.floor(Math.random() * 4);
    buttons[random2()].style.backgroundColor = `rgb(${random()}, ${random()}, ${random()})`

};