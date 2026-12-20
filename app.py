from flask import Flask, send_file
app = Flask(__name__)
@app.route("/")
def home():
    return send_file("index.html")
@app.route("/extra.js")
def extra():
    return send_file("extra.js")
@app.route("/splash.js")
def splash():
    return send_file("splash.js")
app.run(port=5000)
