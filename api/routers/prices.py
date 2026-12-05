"""Price prediction router."""
import os
import httpx
from fastapi import APIRouter, HTTPException, Query
from schemas.prices import PriceOverviewResponse, CommodityRequest, CommodityForecast
from services.price_engine import get_price_overview, get_commodity_detail

router = APIRouter(tags=["Prices"], prefix="/api/prices")


@router.get("/mandi")
async def mandi_prices(offset: int = Query(0, ge=0), limit: int = Query(100, ge=1, le=100), commodity: str = Query("", max_length=100), state: str = Query("", max_length=100)):
    """Fetch reported daily wholesale prices from the configured OGD resource."""
    key = os.getenv("DATA_GOV_IN_API_KEY", "").strip()
    resource = os.getenv("DATA_GOV_IN_MANDI_RESOURCE_ID", "9ef84268-d588-465a-a308-a864a43d0070").strip()
    if not key:
        raise HTTPException(status_code=503, detail="Government market data is not configured. Set DATA_GOV_IN_API_KEY on the API server.")
    params = {"api-key": key, "format": "json", "offset": offset, "limit": limit}
    if commodity.strip():
        params["filters[commodity]"] = commodity.strip()
    if state.strip():
        params["filters[state]"] = state.strip()
    try:
        async with httpx.AsyncClient(timeout=15) as client:
            response = await client.get(f"https://api.data.gov.in/resource/{resource}", params=params)
            response.raise_for_status()
            payload = response.json()
        if not isinstance(payload, dict) or not isinstance(payload.get("records"), list):
            raise ValueError("Unexpected data response")
        return {"records": payload["records"], "total": payload.get("total"), "offset": offset, "limit": limit}
    except (httpx.HTTPError, ValueError):
        raise HTTPException(status_code=502, detail="The government market data service is unavailable or rejected the configured key or resource.")


@router.get("/overview")
async def price_overview():
    """Get market price overview with top gainers, losers, and 6-month forecast."""
    try:
        result = await get_price_overview()
        return result
    except FileNotFoundError:
        raise HTTPException(status_code=503, detail="Price forecast datasets are not installed on the server.")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@router.post("/commodity")
async def commodity_detail(data: CommodityRequest):
    """Get detailed price forecast for a specific commodity."""
    try:
        result = await get_commodity_detail(data.cropName)
        return result
    except FileNotFoundError:
        raise HTTPException(status_code=503, detail="Price forecast datasets are not installed on the server.")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

