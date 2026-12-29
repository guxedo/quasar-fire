from typing import Annotated

from fastapi import FastAPI, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, ConfigDict, Field

from .errors import UndeterminedError
from .location import get_location
from .message import get_message
from .satellites import SATELLITES


class Reading(BaseModel):
    model_config = ConfigDict(strict=True)

    distance: Annotated[float, Field(ge=0, allow_inf_nan=False)]
    message: list[str]


class NamedReading(Reading):
    name: str


class TopSecretRequest(BaseModel):
    satellites: list[NamedReading]


class Position(BaseModel):
    x: float
    y: float


class TopSecretResponse(BaseModel):
    position: Position
    message: str


def decode(readings: dict[str, Reading]) -> TopSecretResponse:
    missing = [name for name in SATELLITES if name not in readings]
    if missing:
        raise UndeterminedError(
            f"not enough information, missing satellites: {', '.join(missing)}"
        )
    ordered = [readings[name] for name in SATELLITES]
    x, y = get_location(*(reading.distance for reading in ordered))
    message = get_message(*(reading.message for reading in ordered))
    # Adding 0.0 turns -0.0 into 0.0.
    position = Position(x=round(x, 2) + 0.0, y=round(y, 2) + 0.0)
    return TopSecretResponse(position=position, message=message)


def create_app() -> FastAPI:
    app = FastAPI(title="Operation Quasar Fire")
    # Latest reading per satellite. The handlers are `async` and never await,
    # so they run one at a time on the event loop and need no lock.
    readings: dict[str, Reading] = {}

    @app.exception_handler(UndeterminedError)
    async def undetermined(_: Request, error: UndeterminedError) -> JSONResponse:
        return JSONResponse({"error": str(error)}, status_code=404)

    @app.exception_handler(RequestValidationError)
    async def invalid(_: Request, error: RequestValidationError) -> JSONResponse:
        first = error.errors()[0]
        field = ".".join(str(part) for part in first["loc"])
        return JSONResponse({"error": f"{field}: {first['msg']}"}, status_code=400)

    @app.exception_handler(HTTPException)
    async def http_error(_: Request, error: HTTPException) -> JSONResponse:
        return JSONResponse({"error": error.detail}, status_code=error.status_code)

    @app.post("/topsecret", include_in_schema=False)
    @app.post("/topsecret/")
    async def top_secret(body: TopSecretRequest) -> TopSecretResponse:
        received: dict[str, Reading] = {}
        for reading in body.satellites:
            name = reading.name.lower()
            if name not in SATELLITES:
                raise HTTPException(400, f"unknown satellite: {reading.name}")
            if name in received:
                raise HTTPException(400, f"duplicated satellite: {reading.name}")
            received[name] = reading
        return decode(received)

    @app.post("/topsecret_split/{satellite_name}")
    async def save_reading(satellite_name: str, body: Reading) -> dict[str, str]:
        name = satellite_name.lower()
        if name not in SATELLITES:
            raise HTTPException(404, f"unknown satellite: {satellite_name}")
        readings[name] = body
        return {"status": f"reading from {name} stored"}

    @app.get("/topsecret_split", include_in_schema=False)
    @app.get("/topsecret_split/")
    async def top_secret_split() -> TopSecretResponse:
        return decode(readings)

    return app


app = create_app()
